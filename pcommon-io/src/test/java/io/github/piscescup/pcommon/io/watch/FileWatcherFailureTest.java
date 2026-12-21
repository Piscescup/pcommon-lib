package io.github.piscescup.pcommon.io.watch;

import io.github.piscescup.pcommon.io.support.FaultFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(15)
class FileWatcherFailureTest {
    @TempDir
    Path root;

    @Test
    void aSpuriousWakeupSkipsDispatchAndUnexpectedServiceClosureIsReported() throws Exception {
        var fs = new Events(root);
        try (var watcher = fs.builder().start()) {
            assertSame(fs.unexpectedClose, assertThrows(ClosedWatchServiceException.class, watcher::await));
            assertSame(fs.unexpectedClose, watcher.failure().orElseThrow());
            assertFalse(watcher.isRunning());
            assertEquals(2, fs.registrations);
            assertEquals(1, fs.resets);
            assertEquals(1, fs.polls);
            assertFalse(fs.isValid());
        }
    }

    enum StopDuring {TAKE, INTERRUPTED_TAKE, RESET}

    @ParameterizedTest
    @EnumSource(StopDuring.class)
    void shutdownDuringEventProcessingDoesNotRescanOrRecordAFailure(StopDuring point) throws Exception {
        var reached = new CountDownLatch(1);
        var fs = new Events(root) {
            int closes;

            @Override
            public void close() throws IOException {
                if (++closes > 1) throw new IOException("Service closed twice");
                super.close();
            }

            @Override
            public WatchKey take() throws InterruptedException {
                if (point == StopDuring.RESET) return super.take();
                reached.countDown();
                assertTrue(closed.await(5, TimeUnit.SECONDS));
                if (point == StopDuring.INTERRUPTED_TAKE) throw new InterruptedException();
                throw new ClosedWatchServiceException();
            }

            @Override
            public boolean reset() {
                reached.countDown();
                try {
                    assertTrue(closed.await(5, TimeUnit.SECONDS));
                } catch (InterruptedException e) {
                    throw new AssertionError(e);
                }
                return super.reset();
            }
        };
        var watcher = fs.builder().start();
        try (watcher) {
            assertTrue(reached.await(5, TimeUnit.SECONDS));
            assertTrue(watcher.isRunning());
        }
        watcher.await();
        watcher.close();
        assertEquals(1, fs.closes);
        assertFalse(watcher.isRunning());
        assertTrue(watcher.failure().isEmpty());
        assertEquals(1, fs.registrations);
        assertEquals(0, fs.polls);
        assertEquals(point == StopDuring.RESET ? 1 : 0, fs.resets);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aFailedCloseWakesAndJoinsTheWaitingWorker(boolean duringPoll) throws Exception {
        var reached = new CountDownLatch(1);
        var cleanup = new IOException("close");
        var fs = new Events(root) {
            Thread waiting;
            int attempts;

            private WatchKey block() throws InterruptedException {
                waiting = Thread.currentThread();
                reached.countDown();
                assertTrue(closed.await(5, TimeUnit.SECONDS));
                throw new ClosedWatchServiceException();
            }

            @Override
            public WatchKey take() throws InterruptedException {
                return duringPoll ? this : block();
            }

            @Override
            public WatchKey poll(long timeout, TimeUnit unit) throws InterruptedException {
                return block();
            }

            @Override
            public void close() throws IOException {
                if (++attempts == 1) throw cleanup;
                super.close();
            }
        };
        try (var watcher = fs.builder().start()) {
            assertTrue(reached.await(5, TimeUnit.SECONDS));
            assertSame(cleanup, assertThrows(IOException.class, watcher::close));
            assertFalse(fs.waiting.isAlive());
            watcher.await();
            assertTrue(watcher.failure().isEmpty());
        }
        assertEquals(2, fs.attempts);
        assertFalse(fs.isValid());
    }

    @Test
    void aFailedCloseWaitsForTheListenerAndKeepsItsOwnFailureSeparate() throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var cleanup = new IOException("close");
        var callback = new IOException("callback");
        var fs = new Events(root) {
            @Override
            public WatchKey take() {
                try {
                    Files.createFile(root.resolve("event"));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
                return this;
            }

            @Override
            public void close() throws IOException {
                super.close();
                throw cleanup;
            }
        };
        var watcher = FileWatcher.builder().directory(fs.root).debounce(Duration.ZERO).onCreate(_ -> {
            entered.countDown();
            try {
                assertTrue(release.await(5, TimeUnit.SECONDS));
            } catch (InterruptedException interrupted) {
                throw new AssertionError(interrupted);
            }
            throw callback;
        }).start();
        var closing = new FutureTask<IOException>(() -> assertThrows(IOException.class, watcher::close));
        try {
            assertTrue(entered.await(5, TimeUnit.SECONDS));
            Thread.startVirtualThread(closing);
            assertTrue(fs.closed.await(5, TimeUnit.SECONDS));
            assertThrows(TimeoutException.class, () -> closing.get(100, TimeUnit.MILLISECONDS));
        } finally {
            release.countDown();
        }
        assertSame(cleanup, closing.get(5, TimeUnit.SECONDS));
        assertSame(callback, assertThrows(IOException.class, watcher::await));
        assertEquals(0, callback.getSuppressed().length);
    }

    @Test
    void anInitialRegistrationFailureRetainsTheServiceCloseFailure() {
        var registration = new AccessDeniedException(root.toString());
        var cleanup = new IOException("close failed");
        var fs = new Events(root) {
            @Override
            protected WatchKey register(Path path, WatchService service, WatchEvent.Kind<?>[] events,
                                        WatchEvent.Modifier... modifiers) throws IOException {
                throw registration;
            }

            @Override
            public void close() throws IOException {
                super.close();
                throw cleanup;
            }
        };
        assertSame(registration, assertThrows(AccessDeniedException.class, () -> fs.builder().start()));
        assertArrayEquals(new Throwable[]{cleanup}, registration.getSuppressed());
        assertFalse(fs.isValid());
    }

    /**
     * One directory and one key. The first take wakes the worker without changing the snapshot.
     */
    private static class Events extends FaultFileSystem implements WatchService, WatchKey {
        final Path root;
        final CountDownLatch closed = new CountDownLatch(1);
        final ClosedWatchServiceException unexpectedClose = new ClosedWatchServiceException();
        int registrations;
        int resets;
        int polls;

        Events(Path root) {
            super(root);
            this.root = wrap(root);
        }

        FileWatcher.Builder builder() {
            return FileWatcher.builder().directory(root).debounce(Duration.ofNanos(1))
                .onChanges(changes -> fail("An unchanged snapshot must not be dispatched"));
        }

        @Override
        protected WatchService watchService() {
            return this;
        }

        @Override
        protected WatchKey register(Path path, WatchService service, WatchEvent.Kind<?>[] events,
                                    WatchEvent.Modifier... modifiers) throws IOException {
            assertSame(this, service);
            assertEquals(root, path);
            registrations++;
            return this;
        }

        @Override
        public WatchKey take() throws InterruptedException {
            if (resets != 0) throw unexpectedClose;
            return this;
        }

        @Override
        public WatchKey poll(long timeout, TimeUnit unit) throws InterruptedException {
            assertEquals(1, unit.toNanos(timeout));
            polls++;
            return null;
        }

        @Override
        public WatchKey poll() {
            return null;
        }

        @Override
        public boolean reset() {
            resets++;
            return isValid();
        }

        @Override
        public boolean isValid() {
            return closed.getCount() != 0;
        }

        @Override
        public List<WatchEvent<?>> pollEvents() {
            return List.of();
        }

        @Override
        public Watchable watchable() {
            return root;
        }

        @Override
        public void cancel() {
            closed.countDown();
        }

        @Override
        public void close() throws IOException {
            closed.countDown();
        }
    }
}

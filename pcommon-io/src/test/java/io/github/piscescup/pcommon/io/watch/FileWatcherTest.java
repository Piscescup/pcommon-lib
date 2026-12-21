package io.github.piscescup.pcommon.io.watch;

import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.file.FileQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

import static io.github.piscescup.pcommon.io.watch.FileChangeType.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(25)
class FileWatcherTest {
    @TempDir
    Path root;

    @Test
    void reportsFullEventPathsAndRelativeBatchKeysWithNoInitialNotifications() throws Exception {
        var existing = Files.writeString(root.resolve("existing.yaml"), "a");
        var events = new LinkedBlockingQueue<FileChangeEvent>();
        var types = new LinkedBlockingQueue<FileChangeType>();
        var batches = new LinkedBlockingQueue<FileChangeSet>();
        var builder = FileWatcher.builder().directory(root).recursive().filterName(name -> name.endsWith(".yaml"))
            .debounce(Duration.ofMillis(30)).onChange(events::add)
            .onCreate(event -> types.add(event.type()))
            .onModify(event -> types.add(event.type()))
            .onDelete(event -> types.add(event.type()))
            .onChanges(batches::add);

        var watcher = builder.start();
        try (watcher) {
            assertTrue(watcher.isRunning());
            builder.onChange(_ -> fail("Running watchers must keep their original listeners"));
            var path = FileUtils.writeAtomically(root.resolve("other.yaml"), "a");
            assertEquals(new FileChangeSet(Set.of(path.getFileName()), Set.of(), Set.of()), next(batches, watcher));
            assertEquals(new FileChangeEvent(CREATE, path), next(events, watcher));
            FileUtils.writeAtomically(existing, "changed");
            assertEquals(Set.of(existing.getFileName()), next(batches, watcher).modified());
            assertEquals(new FileChangeEvent(MODIFY, existing), next(events, watcher));
            Files.delete(existing);
            assertEquals(Set.of(existing.getFileName()), next(batches, watcher).deleted());
            assertEquals(new FileChangeEvent(DELETE, existing), next(events, watcher));
            assertEquals(List.of(CREATE, MODIFY, DELETE), List.copyOf(types));
            assertTrue(batches.isEmpty());
        }
        watcher.await();
        watcher.close();
        assertFalse(watcher.isRunning());
        assertTrue(watcher.failure().isEmpty());
    }

    @Test
    void followsNewDirectoriesAndHonorsOriginalDepthPruningAndFilters() throws Exception {
        var batches = new LinkedBlockingQueue<FileChangeSet>();
        var query = FileQuery.from(root).maxDepth(3).excludeDirectory("target").filesOnly().extension("log");
        try (var watcher = query.watch().onChanges(batches::add).start()) {
            FileUtils.writeUtf8(root.resolve("target/no.log"), "excluded");
            FileUtils.writeUtf8(root.resolve("src/deep/other/no.log"), "too deep");
            FileUtils.writeUtf8(root.resolve("src/readme.md"), "wrong extension");
            Path a = Path.of("src/deep/app.log");
            Path b = Path.of("src/deep/next.log");
            Files.createFile(root.resolve(a));
            assertEquals(Set.of(a), next(batches, watcher).created());
            Files.createFile(root.resolve(b));
            assertEquals(Set.of(b), next(batches, watcher).created());
            FileUtils.deleteRecursively(root.resolve("src"));
            assertEquals(Set.of(a, b), next(batches, watcher).deleted());
            FileUtils.writeAtomically(root.resolve(a), "new tree");
            assertEquals(Set.of(a), next(batches, watcher).created());
            assertTrue(batches.isEmpty());
        }
    }

    @Test
    void coalescesBurstIntoANetBatchAndUsesTheSelectedDigestPolicy() throws Exception {
        var file = Files.writeString(root.resolve("old"), "one");
        var time = Files.getLastModifiedTime(file);
        var deleted = Files.createFile(root.resolve("remove"));
        var batches = new LinkedBlockingQueue<FileChangeSet>();
        var entered = new CountDownLatch(1);
        var proceed = new CountDownLatch(1);
        var trigger = Path.of("trigger");
        var builder = FileQuery.from(root).filesOnly().watch().snapshotMode(SnapshotMode.SHA_256)
            .debounce(Duration.ofMillis(20)).onChanges(changes -> {
                if (!changes.created().contains(trigger)) {
                    batches.add(changes);
                    return;
                }
                entered.countDown();
                try {
                    if (!proceed.await(8, TimeUnit.SECONDS)) throw new IOException("Timed out waiting for edits");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException(e);
                }
            });
        try (var watcher = builder.start()) {
            Files.createFile(root.resolve(trigger));
            try {
                assertTrue(entered.await(8, TimeUnit.SECONDS));
                Files.writeString(file, "two");
                Files.setLastModifiedTime(file, time);
                Files.delete(deleted);
                Files.delete(Files.createFile(root.resolve("transient")));
                Files.writeString(root.resolve("added"), "a");
            } finally {
                proceed.countDown();
            }
            assertEquals(new FileChangeSet(Set.of(Path.of("added")), Set.of(Path.of("old")),
                Set.of(Path.of("remove"))), next(batches, watcher));
        }
    }

    @Test
    void retriesAnInterruptedScanAndKeepsWatchingNewSubdirectories() throws Exception {
        var batches = new LinkedBlockingQueue<FileChangeSet>();
        var vanished = new CountDownLatch(1);
        var query = FileQuery.from(root).recursive().filesOnly().filter(info -> {
            if (info.name().equals("vanish")) {
                try {
                    Files.delete(info.path());
                    vanished.countDown();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
            return true;
        });
        try (var watcher = query.watch().snapshotMode(SnapshotMode.SHA_256)
            .debounce(Duration.ofMillis(20)).onChanges(batches::add).start()) {
            FileUtils.writeAtomically(root.resolve("logs/vanish"), "temp");
            assertTrue(vanished.await(6, TimeUnit.SECONDS));
            Files.createFile(root.resolve("logs/retained"));
            var changes = next(batches, watcher);
            assertEquals(Set.of(Path.of("logs/retained")), changes.created());
            assertEquals(1, changes.size());
            assertTrue(watcher.failure().isEmpty());
        }
    }

    @Test
    void surfacesOriginalListenerFailuresToAwait() throws Exception {
        var failure = new IOException("listener failed");
        try (var watcher = FileQuery.from(root).watch().debounce(Duration.ZERO)
            .onCreate(_ -> {
                throw failure;
            }).start()) {
            Files.createFile(root.resolve("item"));
            assertSame(failure, assertThrows(IOException.class, watcher::await));
            assertSame(failure, watcher.failure().orElseThrow());
            assertFalse(watcher.isRunning());
        }
        var unchecked = new IllegalArgumentException("listener failed");
        try (var watcher = FileQuery.from(root).watch().onChanges(_ -> {
            throw unchecked;
        }).start()) {
            Files.delete(root.resolve("item"));
            assertSame(unchecked, assertThrows(IllegalArgumentException.class, watcher::await));
        }
    }

    @Test
    void exposesAnInterruptedWorkerAsAnIoFailure() throws Exception {
        try (var watcher = FileQuery.from(root).watch().debounce(Duration.ZERO)
            .onCreate(event -> Thread.currentThread().interrupt()).start()) {
            Files.createFile(root.resolve("interrupt"));
            var failure = assertThrows(IOException.class, watcher::await);
            assertInstanceOf(InterruptedException.class, failure.getCause());
            assertSame(failure, watcher.failure().orElseThrow());
            assertFalse(watcher.isRunning());
        }
    }

    @Test
    void closeWaitsForAnActiveListenerAndRestoresTheCallersInterrupt() throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var watcher = FileQuery.from(root).watch().debounce(Duration.ZERO).onCreate(event -> {
            entered.countDown();
            try {
                if (!release.await(8, TimeUnit.SECONDS)) throw new IOException("Listener not released");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Listener was interrupted", e);
            }
        }).start()) {
            Files.createFile(root.resolve("closing"));
            var closing = new FutureTask<Boolean>(() -> {
                watcher.close();
                return Thread.currentThread().isInterrupted();
            });
            try {
                assertTrue(entered.await(6, TimeUnit.SECONDS));
                var caller = Thread.startVirtualThread(closing);
                // Wait until close has signalled the worker, while the listener is still inside the callback.
                while (watcher.isRunning() && !closing.isDone()) Thread.sleep(1);
                assertFalse(closing.isDone());
                caller.interrupt();
            } finally {
                release.countDown();
            }
            assertTrue(closing.get(6, TimeUnit.SECONDS));
            watcher.await();
            assertTrue(watcher.failure().isEmpty());
        }
    }

    @Test
    void awaitRethrowsTheOriginalListenerError() throws Exception {
        var error = new AssertionError("listener");
        try (var watcher = FileQuery.from(root).watch().debounce(Duration.ZERO)
            .onChanges(changes -> {
                throw error;
            }).start()) {
            Files.createFile(root.resolve("error"));
            assertSame(error, assertThrows(AssertionError.class, watcher::await));
            assertSame(error, watcher.failure().orElseThrow());
        }
    }

    @Test
    void aListenerFailureAfterSelfCloseIsNotMistakenForServiceShutdown() throws Exception {
        var reference = new AtomicReference<FileWatcher>();
        var failure = new ClosedWatchServiceException();
        try (var watcher = FileQuery.from(root).watch().onCreate(_ -> {
            reference.get().close();
            throw failure;
        }).start()) {
            reference.set(watcher);
            Files.createFile(root.resolve("item"));
            assertSame(failure, assertThrows(ClosedWatchServiceException.class, watcher::await));
            assertSame(failure, watcher.failure().orElseThrow());
        }
    }

    @Test
    void permitsClosingFromAListenerAndDoesNotJoinItself() throws Exception {
        var reference = new AtomicReference<FileWatcher>();
        try (var watcher = FileQuery.from(root).watch().onChange(_ -> {
                var current = reference.get();
                assertThrows(IllegalStateException.class, current::await);
                current.close();
            }).onChange(_ -> fail("Later listener called after close"))
            .onChanges(_ -> fail("Already closed")).start()) {
            reference.set(watcher);
            Files.createFile(root.resolve("item"));
            watcher.await();
            assertFalse(watcher.isRunning());
            assertTrue(watcher.failure().isEmpty());
        }
    }

    @Test
    void validatesBeforeStartingAndClosesAfterFailureToRegister() {
        assertThrows(IllegalStateException.class, () -> FileWatcher.builder().start());
        assertThrows(IllegalStateException.class, () -> FileQuery.from(root).watch().directory(root));
        assertThrows(IllegalArgumentException.class, () -> FileWatcher.builder().debounce(Duration.ofNanos(-1)));
        assertThrows(NullPointerException.class, () -> FileWatcher.builder().onModify(null));
        assertThrows(NoSuchFileException.class, () -> FileQuery.from(root.resolve("missing")).watch().start());
    }

    private static <T> T next(BlockingQueue<T> queue, FileWatcher watcher) throws InterruptedException {
        T event = queue.poll(6, TimeUnit.SECONDS);
        assertNotNull(event, () -> "Missing notification, worker failure " + watcher.failure());
        return event;
    }
}

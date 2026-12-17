package io.github.piscescup.pcommon.io.stream;

import org.junit.jupiter.api.Test;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ObservableInputStreamTest {
    @Test
    void aStalledReadIsNeitherProgressNorEndOfInput() throws IOException {
        var source = new ByteArrayInputStream(new byte[]{42}) {
            boolean stalled = true;

            @Override
            public int read(byte[] buffer, int offset, int length) {
                if (stalled) {
                    stalled = false;
                    return 0;
                }
                return super.read(buffer, offset, length);
            }
        };
        var events = new ArrayList<String>();
        var observer = new InputStreamObserver() {
            @Override
            public void onRead(byte[] buffer, int offset, int length) {
                events.add("read " + length);
            }

            @Override
            public void onComplete() {
                events.add("done");
            }
        };
        try (var stream = ObservableInputStream.builder(source).observe(observer).build()) {
            var buffer = new byte[2];
            assertEquals(0, stream.read(buffer));
            assertTrue(events.isEmpty());
            assertEquals(1, stream.read(buffer));
            assertEquals(42, buffer[0]);
            assertEquals(-1, stream.read(buffer));
            assertEquals(List.of("read 1", "done"), events);
        }
    }

    @Test
    void readsInOrderIgnoresSkipsAndSignalsOneEofUntilReset() throws IOException {
        var log = new ArrayList<String>();
        var data = new ByteArrayOutputStream();
        var source = new ByteArrayInputStream(new byte[]{1, 2, 3, 4});
        var builder = ObservableInputStream.builder(source).observe(new InputStreamObserver() {
            @Override
            public void onRead(byte[] buffer, int offset, int length) {
                data.write(buffer, offset, length);
                log.add("first:" + length);
            }

            @Override
            public void onComplete() {
                log.add("eof");
            }

            @Override
            public void onClose() {
                log.add("close");
            }
        }).observe(new InputStreamObserver() {
            @Override
            public void onRead(byte[] buffer, int offset, int length) {
                log.add("second:" + length);
            }
        });
        var input = builder.build();
        builder.observe(new InputStreamObserver() {
            @Override
            public void onClose() {
                fail("Builder changes must not affect a built stream");
            }
        });
        assertEquals(4, input.available());
        assertEquals(1, input.read());
        input.skipNBytes(1);
        input.mark(4);
        assertEquals(2, input.read(new byte[6], 2, 4));
        assertEquals(-1, input.read());
        assertEquals(-1, input.read(new byte[2]));
        assertEquals(0, input.read(new byte[0]));
        input.reset();
        assertEquals(2, input.transferTo(OutputStream.nullOutputStream()));
        input.close();
        input.close();
        assertArrayEquals(new byte[]{1, 3, 4, 3, 4}, data.toByteArray());
        assertEquals(List.of("first:1", "second:1", "first:2", "second:2",
            "eof", "first:2", "second:2", "eof", "close"), log);
        assertThrows(IOException.class, input::read);
        assertThrows(IOException.class, input::reset);
    }

    @Test
    void earlyCloseDoesNotAnnounceCompletion() throws IOException {
        var source = new ByteArrayInputStream(new byte[1]);
        var input = ObservableInputStream.builder(source).observe(new InputStreamObserver() {
            @Override
            public void onComplete() {
                fail("No EOF was read");
            }
        }).build();
        input.close();
        assertEquals(1, source.available());
    }

    @Test
    void preservesSourceFailuresAndNotifiesCloseEvenAfterErrors() {
        var source = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("read");
            }

            @Override
            public void close() throws IOException {
                throw new IOException("close");
            }
        };
        var events = new ArrayList<String>();
        var input = ObservableInputStream.builder(source).observe(new InputStreamObserver() {
            @Override
            public void onError(IOException failure) throws IOException {
                events.add(failure.getMessage());
                throw new IOException("observer error");
            }

            @Override
            public void onClose() throws IOException {
                events.add("closed");
                throw new IOException("observer close");
            }
        }).build();
        var first = assertThrows(IOException.class, input::read);
        assertEquals("read", first.getMessage());
        assertEquals("observer error", first.getSuppressed()[0].getMessage());
        assertThrows(IOException.class, () -> input.read(new byte[2]));
        var last = assertThrows(IOException.class, input::close);
        assertEquals("close", last.getMessage());
        assertEquals("observer error", last.getSuppressed()[0].getMessage());
        assertEquals("observer close", last.getSuppressed()[1].getMessage());
        assertEquals(List.of("read", "read", "close", "closed"), events);
    }

    @Test
    void reportsFailuresFromAvailableSkipAndResetWithoutMaskingTheCause() throws IOException {
        var source = new InputStream() {
            @Override
            public int read() {
                return -1;
            }

            @Override
            public int available() throws IOException {
                throw new IOException("available");
            }

            @Override
            public long skip(long count) throws IOException {
                throw new IOException("skip");
            }

            @Override
            public void reset() throws IOException {
                throw new IOException("reset");
            }
        };
        var errors = new ArrayList<IOException>();
        var observer = new InputStreamObserver() {
            @Override
            public void onError(IOException failure) throws IOException {
                errors.add(failure);
                throw failure;
            }
        };
        try (var input = ObservableInputStream.builder(source)
            .observe(new InputStreamObserver() {
            }).observe(observer).build()) {
            var available = assertThrows(IOException.class, input::available);
            var skip = assertThrows(IOException.class, () -> input.skip(1));
            var reset = assertThrows(IOException.class, input::reset);
            assertEquals(List.of(available, skip, reset), errors);
            assertEquals(0, reset.getSuppressed().length);
            assertEquals(-1, input.read());
        }
    }

    @Test
    void closesObserversAfterAnUncheckedSourceFailure() throws IOException {
        var failure = new IllegalStateException("source");
        var source = new ByteArrayInputStream(new byte[1]) {
            @Override
            public void close() {
                throw failure;
            }
        };
        var input = ObservableInputStream.builder(source).observe(new InputStreamObserver() {
            @Override
            public void onClose() throws IOException {
                throw new IOException("observer");
            }
        }).build();
        assertEquals(0, input.read());
        assertSame(failure, assertThrows(IllegalStateException.class, input::close));
        assertEquals("observer", failure.getSuppressed()[0].getMessage());
    }

    @Test
    void aggregatesCallbackFailuresWithoutMisreportingThemAsSourceErrors() throws IOException {
        var first = new IOException("first");
        var second = new IOException("second");
        class BrokenObserver implements InputStreamObserver {
            private final IOException failure;

            BrokenObserver(IOException failure) {
                this.failure = failure;
            }

            @Override
            public void onRead(byte[] buffer, int offset, int length) throws IOException {
                throw failure;
            }

            @Override
            public void onError(IOException failure) {
                fail("The source did not fail");
            }
        }
        var source = new ByteArrayInputStream(new byte[1]);
        try (var input = ObservableInputStream.builder(source)
            .observe(new BrokenObserver(first)).observe(new BrokenObserver(second)).build()) {
            assertSame(first, assertThrows(IOException.class, input::read));
            assertArrayEquals(new Throwable[]{second}, first.getSuppressed());
            assertEquals(-1, input.read());
        }
    }
}

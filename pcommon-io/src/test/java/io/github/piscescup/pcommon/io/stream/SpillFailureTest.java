package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.support.FaultFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.invoke.MethodHandles;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SpillFailureTest {
    @TempDir
    Path directory;

    @Test
    void counterOverflowRejectsTheEntireWriteBeforeItReachesDisk() throws Exception {
        try (var output = new ThresholdOutputStream(DataSize.ZERO, directory)) {
            output.write(1);
            assertTrue(output.spilled());
            // Advance just the logical count. The backing file remains small enough to inspect.
            var lookup = MethodHandles.privateLookupIn(ThresholdOutputStream.class, MethodHandles.lookup());
            lookup.findVarHandle(ThresholdOutputStream.class, "count", long.class).set(output, Long.MAX_VALUE - 1);

            assertThrowsExactly(IOException.class, () -> output.write(new byte[]{2, 3}));
            assertEquals(Long.MAX_VALUE - 1, output.size().toBytes());
            output.write(4);
            output.write(new byte[0]);
            assertEquals(Long.MAX_VALUE, output.size().toBytes());
            assertThrowsExactly(IOException.class, () -> output.write(5));
            assertEquals(Long.MAX_VALUE, output.size().toBytes());
            try (var input = output.openStream()) {
                assertArrayEquals(new byte[]{1, 4}, input.readAllBytes());
            }
        }
        assertTrue(FileUtils.isEmpty(directory));
    }

    @Test
    void failedOpenRemovesTheNewTemporaryFileAndKeepsTheInMemoryPrefix() throws IOException {
        var denied = new IOException("open");
        var fs = new FaultFileSystem(directory) {
            @Override
            public OutputStream newOutputStream(Path path, OpenOption... options) throws IOException {
                assertTrue(Files.exists(unwrap(path)));
                throw denied;
            }
        };
        try (var output = new ThresholdOutputStream(DataSize.ofBytes(2), fs.wrap(directory))) {
            output.write(new byte[]{1, 2});
            assertSame(denied, assertThrows(IOException.class, () -> output.write(3)));
            assertTrue(FileUtils.isEmpty(directory));
            assertFalse(output.spilled());
            assertEquals(DataSize.ofBytes(2), output.size());
            try (var input = output.openStream()) {
                assertArrayEquals(new byte[]{1, 2}, input.readAllBytes());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aPartialSpillCanBeRetriedWithoutLosingOrDuplicatingThePrefix(boolean failClose) throws IOException {
        var writeFailure = new IOException("disk full");
        var closeFailure = new IOException("flush");
        var fs = new FaultFileSystem(directory) {
            int opens;
            int closes;

            @Override
            public OutputStream newOutputStream(Path path, OpenOption... options) throws IOException {
                var sink = super.newOutputStream(path, options);
                if (++opens > 1) return sink;
                return new OutputStream() {
                    int remaining = 1;

                    @Override
                    public void write(int value) throws IOException {
                        if (remaining-- == 0) throw writeFailure;
                        sink.write(value);
                    }

                    @Override
                    public void close() throws IOException {
                        closes++;
                        sink.close();
                        if (failClose) throw closeFailure;
                    }
                };
            }
        };
        try (var output = new ThresholdOutputStream(DataSize.ofBytes(3), fs.wrap(directory))) {
            output.write(new byte[]{1, 2, 3});
            assertSame(writeFailure, assertThrows(IOException.class, () -> output.write(4)));
            assertArrayEquals(failClose ? new Throwable[]{closeFailure} : new Throwable[0], writeFailure.getSuppressed());
            assertEquals(1, fs.closes);
            assertFalse(output.spilled());
            assertEquals(DataSize.ofBytes(3), output.size());
            assertTrue(FileUtils.isEmpty(directory));
            output.write(5);
            assertTrue(output.spilled());
            try (var input = output.openStream()) {
                assertArrayEquals(new byte[]{1, 2, 3, 5}, input.readAllBytes());
            }
        }
        assertTrue(FileUtils.isEmpty(directory));
    }

    @Test
    void anUndeletableTemporaryFileDoesNotMaskTheFailedOpen() throws IOException {
        var opening = new IOException("open");
        var cleanup = new IOException("cleanup");
        var fs = new FaultFileSystem(directory) {
            @Override
            public OutputStream newOutputStream(Path path, OpenOption... options) throws IOException {
                throw opening;
            }

            @Override
            public void delete(Path path) throws IOException {
                throw cleanup;
            }
        };
        try (var output = new ThresholdOutputStream(DataSize.ZERO, fs.wrap(directory))) {
            assertSame(opening, assertThrows(IOException.class, () -> output.write(1)));
            assertArrayEquals(new Throwable[]{cleanup}, opening.getSuppressed());
            assertEquals(DataSize.ZERO, output.size());
        }
    }

    @Test
    void aFailedDeleteLeavesOnlyCleanupAvailableForRetry() throws IOException {
        var cleanup = new IOException("delete");
        var fs = new FaultFileSystem(directory) {
            int attempts;

            @Override
            public void delete(Path path) throws IOException {
                if (++attempts == 1) throw cleanup;
                super.delete(path);
            }
        };
        var output = new ThresholdOutputStream(DataSize.ZERO, fs.wrap(directory));
        try (output) {
            output.write(1);
            assertSame(cleanup, assertThrows(IOException.class, output::close));
            assertFalse(FileUtils.isEmpty(directory));
            assertClosed(output);
        }
        output.close();
        assertEquals(2, fs.attempts);
        assertTrue(FileUtils.isEmpty(directory));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aFailedSealCannotExposePartialContentOrMaskCleanupErrors(boolean sealOnRead) throws IOException {
        var seal = new IOException("close");
        var cleanup = new IOException("delete");
        var fs = new FaultFileSystem(directory) {
            int closes;
            int deletes;

            @Override
            public OutputStream newOutputStream(Path path, OpenOption... options) throws IOException {
                return new FilterOutputStream(super.newOutputStream(path, options)) {
                    @Override
                    public void close() throws IOException {
                        closes++;
                        super.close();
                        throw seal;
                    }
                };
            }

            @Override
            public void delete(Path path) throws IOException {
                if (++deletes == 1) throw cleanup;
                super.delete(path);
            }
        };
        var output = new ThresholdOutputStream(DataSize.ZERO, fs.wrap(directory));
        try (output) {
            output.write(1);
            if (sealOnRead) {
                assertSame(seal, assertThrows(IOException.class, output::openStream));
                assertClosed(output);
                assertSame(cleanup, assertThrows(IOException.class, output::close));
            } else {
                assertSame(seal, assertThrows(IOException.class, output::close));
                assertArrayEquals(new Throwable[]{cleanup}, seal.getSuppressed());
            }
            assertClosed(output);
        }
        assertEquals(1, fs.closes);
        assertEquals(2, fs.deletes);
        assertTrue(FileUtils.isEmpty(directory));
    }

    private static void assertClosed(ThresholdOutputStream output) {
        assertThrows(IOException.class, () -> output.write(2));
        assertThrows(IOException.class, output::flush);
        assertThrows(IOException.class, output::openStream);
    }

    @Test
    void replayLimitRemainsPrimaryWhenSpillCleanupFails() {
        var cleanup = new IOException("cleanup");
        var fs = new FaultFileSystem(directory) {
            @Override
            public void delete(Path path) throws IOException {
                throw cleanup;
            }
        };
        var source = new ByteArrayInputStream(new byte[]{1, 2, 3, 4});
        var builder = ReplayableInput.builder().tempDirectory(fs.wrap(directory))
            .memoryThreshold(DataSize.ZERO).maxSize(DataSize.ofBytes(2));
        var failure = assertThrows(SizeLimitExceededException.class, () -> builder.capture(source));
        assertArrayEquals(new Throwable[]{cleanup}, failure.getSuppressed());
        assertEquals(4, source.read());
    }
}

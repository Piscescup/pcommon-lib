package io.github.piscescup.pcommon.io.reader;

import io.github.piscescup.pcommon.io.support.FaultFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.Set;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static java.nio.charset.StandardCharsets.UTF_32BE;
import static org.junit.jupiter.api.Assertions.*;

class ReverseLineReaderFailureTest {
    @TempDir
    Path directory;

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void zeroByteReadsFailDuringPrefixAndBlockLoading(int stallAt) {
        var stalled = new VirtualFile(128) {
            int reads;

            @Override
            int readAt(long position, ByteBuffer target) throws IOException {
                if (++reads < stallAt) return super.readAt(position, target);
                assertEquals(stallAt, reads, "A stalled read must not spin");
                return 0;
            }
        };
        var error = assertThrowsExactly(IOException.class, () -> {
            try (var reader = ReverseLineReader.open(stalled.path())) {
                reader.readLine();
            }
        });
        assertTrue(error.getMessage().contains("progress"));
        assertEquals(stallAt, stalled.reads);
        assertEquals(1, stalled.closes);
    }

    enum FailurePoint {PARTIAL_BLOCK, SPLIT_CRLF, LINE_REREAD, ONLY_LINE}

    @ParameterizedTest
    @EnumSource(FailurePoint.class)
    void retryAfterTransientFailureReadsTheSameWholeLine(FailurePoint point) throws IOException {
        String prefix = switch (point) {
            case SPLIT_CRLF -> "a\r\n";
            case ONLY_LINE -> "";
            default -> "a\n";
        };
        String last = "x".repeat(point == FailurePoint.SPLIT_CRLF ? 8191 : 16_382);
        byte[] bytes = (prefix + last).getBytes(US_ASCII);
        var failure = new IOException("transient read error");
        var file = new VirtualFile(bytes.length) {
            boolean failed;

            @Override
            int readAt(long position, ByteBuffer target) throws IOException {
                if (!failed) {
                    if (point == FailurePoint.PARTIAL_BLOCK && position == 0 && target.remaining() == 8192) {
                        // Copy the separator over the beginning of the cached block, then fail.
                        target.put(bytes, 0, 2);
                        return 2;
                    }
                    boolean interrupt = switch (point) {
                        case PARTIAL_BLOCK -> position == 2 && target.position() == 2;
                        case SPLIT_CRLF -> position == 0 && target.remaining() == 2;
                        case LINE_REREAD, ONLY_LINE ->
                            position == prefix.length() && target.remaining() == last.length();
                    };
                    if (interrupt) {
                        failed = true;
                        throw failure;
                    }
                }
                int count = Math.min(target.remaining(), bytes.length - (int) position);
                target.put(bytes, (int) position, count);
                return count;
            }
        };
        try (var reader = ReverseLineReader.open(file.path())) {
            assertSame(failure, assertThrows(IOException.class, reader::readLine));
            var retried = reader.readLine().orElseThrow();
            assertEquals(last.length(), retried.length());
            assertEquals(last, retried);
            if (!prefix.isEmpty()) assertEquals("a", reader.readLine().orElseThrow());
            assertTrue(reader.readLine().isEmpty());
        }
    }

    @Test
    void readsJustTheLastLineAtTheLargestSeekableOffset() throws IOException {
        byte[] tail = "\r\nlast\r\n".getBytes(US_ASCII);
        var file = new VirtualFile(Long.MAX_VALUE) {
            @Override
            int readAt(long position, ByteBuffer target) throws IOException {
                if (position == 0) return super.readAt(position, target);
                assertTrue(position >= Long.MAX_VALUE - 8192, "Only the final block is needed");
                int count = super.readAt(position, target);
                target.put(target.position() - tail.length, tail);
                return count;
            }
        };
        try (var reader = ReverseLineReader.open(file.path(), US_ASCII)) {
            assertEquals("last", reader.readLine().orElseThrow());
        }
        assertEquals(1, file.closes);
    }

    @Test
    void rejectsAWholeLineLargerThanAnArrayWithoutAllocatingIt() throws IOException {
        long length = 1L << 31;
        var file = new VirtualFile(length);
        try (var reader = ReverseLineReader.open(file.path(), UTF_32BE)) {
            var failure = assertThrowsExactly(IOException.class, reader::readLine);
            assertEquals("Line is too large", failure.getMessage());
        }
        assertEquals(1, file.closes);
    }

    /**
     * Seekable test input. By default it supplies NUL code points from one reusable block.
     */
    private class VirtualFile extends FaultFileSystem {
        private final byte[] zeros = new byte[8192];
        private final long length;
        int closes;

        VirtualFile(long length) {
            super(directory);
            this.length = length;
        }

        Path path() {
            return wrap(directory.resolve("zeros"));
        }

        int readAt(long position, ByteBuffer target) throws IOException {
            if (position >= length) return -1;
            int count = (int) Math.min(length - position, Math.min(zeros.length, target.remaining()));
            target.put(zeros, 0, count);
            return count;
        }

        @Override
        public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options,
                                                  FileAttribute<?>... attrs) {
            assertEquals(path(), path);
            return new SeekableByteChannel() {
                long offset;

                @Override
                public int read(ByteBuffer target) throws IOException {
                    int count = readAt(offset, target);
                    if (count > 0) offset += count;
                    return count;
                }

                @Override
                public long size() {
                    return length;
                }

                @Override
                public long position() {
                    return offset;
                }

                @Override
                public SeekableByteChannel position(long position) {
                    offset = position;
                    return this;
                }

                @Override
                public boolean isOpen() {
                    return closes == 0;
                }

                @Override
                public void close() {
                    closes++;
                }

                @Override
                public int write(ByteBuffer buffer) {
                    return fail("unexpected write");
                }

                @Override
                public SeekableByteChannel truncate(long size) {
                    return fail("unexpected truncate");
                }
            };
        }
    }
}

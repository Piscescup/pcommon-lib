package io.github.piscescup.pcommon.io.reader;

import io.github.piscescup.pcommon.io.support.FaultFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CoderResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static java.nio.file.StandardOpenOption.APPEND;
import static org.junit.jupiter.api.Assertions.*;

class FileTailerFailureTest {
    @TempDir
    Path directory;

    @Test
    void drainsRepeatedDecoderOverflowsWithoutDroppingOrRepeatingLines() throws IOException {
        var contents = "abcd".repeat(5_000);
        var file = Files.writeString(directory.resolve("expanded.log"), contents);
        try (var tailer = FileTailer.builder().charset(new OneLinePerByte()).open(file)) {
            var lines = tailer.poll();
            assertEquals(contents.length(), lines.size());
            for (int i = 0; i < lines.size(); i++) {
                assertEquals(new Line(i + 1, String.valueOf(contents.charAt(i))), lines.get(i));
            }
            assertTrue(tailer.poll().isEmpty());
        }
    }

    @Test
    void replayingAnExpandingDecoderDiscardsAllHistoricalLines() throws IOException {
        var path = Files.writeString(directory.resolve("history.log"), "x".repeat(20_000));
        try (var tailer = FileTailer.builder().startAtEnd().charset(new OneLinePerByte()).open(path)) {
            assertTrue(tailer.poll().isEmpty());
            Files.writeString(path, "ab", APPEND);
            assertEquals(List.of(new Line(1, "a"), new Line(2, "b")), tailer.poll());
        }
    }

    @Test
    void retriesFromTheBeginningIfTheFileIsTruncatedAfterMeasuringItsSize() throws IOException {
        var file = Files.writeString(directory.resolve("shrinking.log"), "old\n");
        var fs = new FaultFileSystem(directory) {
            boolean truncate = true;

            @Override
            public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options,
                                                      FileAttribute<?>... attrs) throws IOException {
                if (truncate) {
                    truncate = false;
                    Files.writeString(file, "");
                }
                return super.newByteChannel(path, options, attrs);
            }
        };
        try (var tailer = FileTailer.open(fs.wrap(file))) {
            assertTrue(tailer.poll().isEmpty());
            Files.writeString(file, "new\n");
            assertEquals(List.of(new Line(1, "new")), tailer.poll());
        }
    }

    @Test
    void reportsTruncationDuringDecoderInitialization() throws IOException {
        var file = Files.writeString(directory.resolve("history.log"), "a".repeat(128));
        var fs = new FaultFileSystem(directory) {
            @Override
            public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options,
                                                      FileAttribute<?>... attrs) throws IOException {
                Files.writeString(file, "");
                return super.newByteChannel(path, options, attrs);
            }
        };
        var builder = FileTailer.builder().startAtEnd().charset(new OneLinePerByte());
        var failure = assertThrows(IOException.class, () -> builder.open(fs.wrap(file)));
        assertTrue(failure.getMessage().contains("truncated"));
    }

    @Test
    void closingFromACallbackStopsEvenWhenTheDecoderHasMoreOutput() throws IOException {
        var file = Files.writeString(directory.resolve("stop.log"), "a".repeat(20_000));
        var tailer = FileTailer.builder().charset(new OneLinePerByte()).open(file);
        var delivered = new ArrayList<Line>();
        try (tailer) {
            tailer.poll(line -> {
                delivered.add(line);
                tailer.close();
            });
            assertEquals(List.of(new Line(1, "a")), delivered);
            assertThrows(IOException.class, tailer::poll);
        }
    }

    @Test
    void aTruncatedSampleIsNotReusedAsThePrefixOfTheNextFile() throws IOException {
        var file = Files.writeString(directory.resolve("short.log"), "one\n");
        try (var tailer = FileTailer.open(file)) {
            tailer.poll(line -> {
                assertEquals(new Line(1, "one"), line);
                Files.writeString(file, "");
            });
            Files.writeString(file, "replacement\n", APPEND);
            assertEquals(List.of(new Line(1, "replacement")), tailer.poll());
        }
    }

    @Test
    void aNewFileKeyResetsPartialLinesEvenWhenTheOldBytesAreIdentical() throws IOException {
        var file = Files.writeString(directory.resolve("rotated.log"), "first\nprefix");
        var fs = new FaultFileSystem(directory) {
            int generation;

            @Override
            public <A extends BasicFileAttributes> A readAttributes(Path path, Class<A> type, LinkOption... options)
                throws IOException {
                var attributes = super.readAttributes(path, type, options);
                return type.cast(new Generation(attributes, generation));
            }
        };
        try (var tailer = FileTailer.open(fs.wrap(file))) {
            assertEquals(List.of(new Line(1, "first")), tailer.poll());
            assertTrue(tailer.poll().isEmpty());
            fs.generation++;
            Files.writeString(file, " first\n", APPEND);
            assertEquals(List.of(new Line(1, "first"), new Line(2, "prefix first")), tailer.poll());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void stalledReadsAreTerminalAndCloseFailuresAreSuppressed(boolean sampleAtOpen) throws IOException {
        var file = Files.writeString(directory.resolve("stall.log"), "data\n");
        var closing = new IOException("close");
        var fs = new FaultFileSystem(directory) {
            int closes;

            @Override
            public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options,
                                                      FileAttribute<?>... attrs) {
                return new SeekableByteChannel() {
                    int reads;

                    @Override
                    public int read(ByteBuffer buffer) {
                        assertEquals(1, ++reads, "a stalled read must not be retried in a loop");
                        return 0;
                    }

                    @Override
                    public long size() {
                        return 5;
                    }

                    @Override
                    public long position() {
                        return 0;
                    }

                    @Override
                    public SeekableByteChannel position(long next) {
                        return this;
                    }

                    @Override
                    public int write(ByteBuffer buffer) {
                        return fail("unexpected write");
                    }

                    @Override
                    public SeekableByteChannel truncate(long size) {
                        return fail("unexpected truncate");
                    }

                    @Override
                    public boolean isOpen() {
                        return closes == 0;
                    }

                    @Override
                    public void close() throws IOException {
                        closes++;
                        throw closing;
                    }
                };
            }
        };
        var path = fs.wrap(file);
        IOException failure;
        if (sampleAtOpen) {
            failure = assertThrows(IOException.class, () -> FileTailer.builder().startAtEnd().open(path));
            assertTrue(failure.getMessage().contains("sample"));
        } else {
            try (var tailer = FileTailer.open(path)) {
                failure = assertThrows(IOException.class, tailer::poll);
                assertTrue(failure.getMessage().contains("progress"));
                assertThrows(IOException.class, tailer::poll);
            }
        }
        assertArrayEquals(new Throwable[]{closing}, failure.getSuppressed());
        assertEquals(1, fs.closes);
    }

    private record Generation(BasicFileAttributes source, Integer fileKey) implements BasicFileAttributes {
        @Override
        public FileTime lastModifiedTime() {
            return source.lastModifiedTime();
        }

        @Override
        public FileTime lastAccessTime() {
            return source.lastAccessTime();
        }

        @Override
        public FileTime creationTime() {
            return source.creationTime();
        }

        @Override
        public boolean isRegularFile() {
            return source.isRegularFile();
        }

        @Override
        public boolean isDirectory() {
            return source.isDirectory();
        }

        @Override
        public boolean isSymbolicLink() {
            return source.isSymbolicLink();
        }

        @Override
        public boolean isOther() {
            return source.isOther();
        }

        @Override
        public long size() {
            return source.size();
        }
    }

    /**
     * Expands a full byte buffer to twice as many characters, including a line break after each byte.
     */
    private static final class OneLinePerByte extends Charset {
        OneLinePerByte() {
            super("X-Line-Per-Byte", null);
        }

        @Override
        public boolean contains(Charset other) {
            return other == this;
        }

        @Override
        public CharsetEncoder newEncoder() {
            throw new UnsupportedOperationException();
        }

        @Override
        public CharsetDecoder newDecoder() {
            return new CharsetDecoder(this, 2, 2) {
                @Override
                protected CoderResult decodeLoop(ByteBuffer in, CharBuffer out) {
                    while (in.hasRemaining()) {
                        if (out.remaining() < 2) return CoderResult.OVERFLOW;
                        out.put((char) Byte.toUnsignedInt(in.get())).put('\n');
                    }
                    return CoderResult.UNDERFLOW;
                }
            };
        }
    }
}

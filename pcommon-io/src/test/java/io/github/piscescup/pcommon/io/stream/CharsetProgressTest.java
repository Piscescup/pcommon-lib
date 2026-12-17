package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.reader.FileTailer;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CoderResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CharsetProgressTest {
    static Stream<CoderResult> stalled() {
        return Stream.of(CoderResult.UNDERFLOW, CoderResult.OVERFLOW);
    }

    @ParameterizedTest
    @MethodSource("stalled")
    void anEncoderThatCannotAdvanceFailsOnceInsteadOfSpinning(CoderResult result) throws IOException {
        var source = new StringReader("x".repeat(32_768));
        try (var input = new ReaderInputStream(source, new StalledCharset(result))) {
            var failure = assertThrowsExactly(IOException.class, input::read);
            assertEquals(result.isOverflow() ? "Encoder made no progress" : "Encoder consumed no characters",
                failure.getMessage());
            assertThrows(IOException.class, input::read);
            assertThrows(IOException.class, input::available);
        }
        assertThrows(IOException.class, source::read);
    }

    @ParameterizedTest
    @MethodSource("stalled")
    void aDecoderThatCannotAdvanceDoesNotFlushOrWriteGarbage(CoderResult result) throws IOException {
        var sink = new StringWriter();
        try (var output = new WriterOutputStream(sink, new StalledCharset(result))) {
            var failure = assertThrowsExactly(IOException.class, () -> output.write(new byte[32_768]));
            assertEquals(result.isOverflow() ? "Decoder made no progress" : "Decoder consumed no bytes",
                failure.getMessage());
            assertThrows(IOException.class, () -> output.write(1));
            assertThrows(IOException.class, output::flush);
        }
        assertEquals("", sink.toString());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aStalledLogDecoderFailsOnlyWhenNeitherBufferAdvances(boolean shift, @TempDir Path root)
        throws IOException {
        var path = Files.writeString(root.resolve("input.log"), shift ? "\u001Bline\n" : "line\n");
        var charset = new StalledCharset(CoderResult.OVERFLOW);
        try (var tailer = FileTailer.builder().charset(charset).open(path)) {
            var failure = assertThrowsExactly(IOException.class,
                () -> tailer.poll(line -> fail("Unexpected line " + line)));
            assertTrue(failure.getMessage().contains("progress"));
            assertThrows(IOException.class, tailer::poll);
        }
        assertEquals(shift ? 2 : 1, charset.attempts);
    }

    /**
     * Models a third-party codec that cannot fit a single unit in the adapter's buffers.
     */
    private static final class StalledCharset extends Charset {
        private final CoderResult result;
        private int attempts;

        StalledCharset(CoderResult result) {
            super("X-Stalled", null);
            this.result = result;
        }

        @Override
        public boolean contains(Charset charset) {
            return charset == this;
        }

        private CoderResult stalledResult() {
            if (++attempts > 2) fail("codec invoked repeatedly without progress");
            return result;
        }

        @Override
        public CharsetDecoder newDecoder() {
            return new CharsetDecoder(this, 1, 16_384) {
                @Override
                protected CoderResult decodeLoop(ByteBuffer in, CharBuffer out) {
                    if (!in.hasRemaining()) return CoderResult.UNDERFLOW;
                    // A shift marker consumes input without producing a character.
                    if (in.get(in.position()) == 0x1B) in.get();
                    return stalledResult();
                }
            };
        }

        @Override
        public CharsetEncoder newEncoder() {
            return new CharsetEncoder(this, 1, 1) {
                @Override
                public boolean isLegalReplacement(byte[] replacement) {
                    return true;
                }

                @Override
                protected CoderResult encodeLoop(CharBuffer in, ByteBuffer out) {
                    return in.hasRemaining() ? stalledResult() : CoderResult.UNDERFLOW;
                }
            };
        }
    }
}

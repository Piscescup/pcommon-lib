package io.github.piscescup.pcommon.io;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.charset.MalformedInputException;
import java.util.Random;

import static java.nio.charset.StandardCharsets.UTF_16LE;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class IOUtilsTest {
    private static final byte[] TEXT = "a中😀".getBytes(UTF_8);

    @Test
    void acceptsExactByteLimitsAndNeverReturnsPartialCharacters() throws IOException {
        var exact = DataSize.ofBytes(TEXT.length);
        assertEquals("a中😀", IOUtils.readUtf8(new ByteArrayInputStream(TEXT), exact));
        assertEquals("a中😀", IOUtils.readUtf8(new ByteArrayInputStream(TEXT)));
        var shortLimit = DataSize.ofBytes(3);
        var input = new ByteArrayInputStream(TEXT);
        var error = assertThrows(SizeLimitExceededException.class, () -> IOUtils.readUtf8(input, shortLimit));
        assertEquals(shortLimit, error.limit());
        assertEquals(TEXT.length - 4, input.available());
        assertThrows(MalformedInputException.class,
            () -> IOUtils.readUtf8(new ByteArrayInputStream(new byte[]{(byte) 0xC3})));
    }

    @Test
    void supportsDifferentEncodingsAndLimitsLargerThanAnArray() throws IOException {
        byte[] encoded = "π".getBytes(UTF_16LE);
        assertEquals("π", IOUtils.readString(new ByteArrayInputStream(encoded), UTF_16LE));
        assertEquals("π", IOUtils.readString(new ByteArrayInputStream(encoded), UTF_16LE,
            DataSize.ofBytes(Long.MAX_VALUE)));
        assertArrayEquals(TEXT, IOUtils.readBytes(new ByteArrayInputStream(TEXT)));
        assertArrayEquals(new byte[0], IOUtils.readBytes(InputStream.nullInputStream(), DataSize.ZERO));
        assertThrows(SizeLimitExceededException.class,
            () -> IOUtils.readBytes(new ByteArrayInputStream(TEXT), DataSize.ZERO));
    }

    @Test
    void hugeLimitsDoNotRequestMoreThanTheJdkCanReturnInOneArray() throws IOException {
        var input = new ByteArrayInputStream(TEXT) {
            @Override
            public byte[] readNBytes(int length) throws IOException {
                assertEquals(Integer.MAX_VALUE - 8, length);
                return super.readNBytes(length);
            }
        };
        assertArrayEquals(TEXT, IOUtils.readBytes(input, DataSize.ofBytes(Long.MAX_VALUE)));
    }

    @Test
    void distinguishesArrayExhaustionFromTheCallersLimitAndProbesOnlyOnce() throws IOException {
        var unlimited = DataSize.ofBytes(Long.MAX_VALUE);
        var input = new ByteArrayInputStream(new byte[]{1, 2, 3, 4, 5});
        var arrayFailure = assertThrowsExactly(IOException.class, () -> IOUtils.readBytes(input, unlimited, 3));
        assertEquals("Input does not fit in a byte array", arrayFailure.getMessage());
        assertEquals(5, input.read());

        input.reset();
        var limit = DataSize.ofBytes(3);
        var userFailure = assertThrows(SizeLimitExceededException.class, () -> IOUtils.readBytes(input, limit, 3));
        assertEquals(limit, userFailure.limit());
        assertEquals(5, input.read());

        input.reset();
        assertArrayEquals(new byte[]{1, 2, 3, 4, 5}, IOUtils.readBytes(input, unlimited, 5));
    }

    @Test
    void handlesShortReadsWithoutTrustingAvailable() throws IOException {
        byte[] bytes = new byte[20_000];
        new Random(25).nextBytes(bytes);
        var limit = DataSize.ofBytes(bytes.length);
        var input = new ByteArrayInputStream(bytes) {
            @Override
            public int available() {
                return 0;
            }

            @Override
            public int read(byte[] buffer, int offset, int length) {
                return super.read(buffer, offset, Math.min(13, length));
            }
        };
        var output = new ByteArrayOutputStream();
        assertEquals(bytes.length, IOUtils.copy(input, output, limit));
        assertArrayEquals(bytes, output.toByteArray());
        input.reset();
        assertArrayEquals(bytes, IOUtils.readBytes(input, limit));
    }

    @Test
    void copiesThePermittedPrefixAndConsumesOnlyOneExtraByte() throws IOException {
        var input = new ByteArrayInputStream(TEXT);
        var output = new ByteArrayOutputStream();
        var limit = DataSize.ofBytes(1);
        var error = assertThrows(SizeLimitExceededException.class, () -> IOUtils.copy(input, output, limit));
        assertEquals(limit, error.limit());
        assertEquals("a", output.toString(UTF_8));
        assertEquals(TEXT.length - 2, input.available());
        assertThrows(SizeLimitExceededException.class, () -> IOUtils.copy(input, output, DataSize.ZERO));
        assertEquals(1, output.size());
        assertEquals(0, IOUtils.copy(InputStream.nullInputStream(), output, DataSize.ZERO));
    }

    @Test
    void neverClosesOrFlushesCallerOwnedStreams() throws IOException {
        var input = new ByteArrayInputStream(TEXT) {
            @Override
            public void close() {
                fail("Closed caller input");
            }
        };
        var output = new ByteArrayOutputStream() {
            @Override
            public void close() {
                fail("Closed caller output");
            }

            @Override
            public void flush() {
                fail("Flushed caller output");
            }
        };
        assertEquals(TEXT.length, IOUtils.copy(input, output, DataSize.ofKilobytes(1)));
        input.reset();
        assertEquals(TEXT.length, IOUtils.copy(input, output));
        input.reset();
        assertEquals("a中😀", IOUtils.readUtf8(input));
        assertEquals("a中😀a中😀", output.toString(UTF_8));
    }

    @Test
    void copiesCharactersAndCountsUtf16CodeUnits() throws IOException {
        var reader = new StringReader("a中😀");
        var writer = new StringWriter();
        assertEquals(4, IOUtils.copy(reader, writer));
        writer.write('!');
        assertEquals("a中😀!", writer.toString());
        assertEquals(-1, reader.read());
    }

    @Test
    void propagatesTheOriginalFailureAndValidatesBeforeReading() {
        var failure = new IOException("read failure");
        var input = new InputStream() {
            @Override
            public int read() throws IOException {
                throw failure;
            }
        };
        assertSame(failure, assertThrows(IOException.class,
            () -> IOUtils.copy(input, new ByteArrayOutputStream(), DataSize.ofBytes(4))));
        assertSame(failure, assertThrows(IOException.class, () -> IOUtils.readUtf8(input)));
        assertThrows(NullPointerException.class, () -> IOUtils.readString(input, null));
        assertThrows(NullPointerException.class, () -> IOUtils.readBytes(input, null));
        assertThrows(NullPointerException.class, () -> IOUtils.copy(input, null, DataSize.ZERO));
    }
}

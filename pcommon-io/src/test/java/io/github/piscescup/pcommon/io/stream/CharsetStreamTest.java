package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.IOUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.nio.charset.MalformedInputException;
import java.nio.charset.UnmappableCharacterException;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class CharsetStreamTest {
    @ParameterizedTest
    @ValueSource(strings = {"UTF-8", "UTF-16", "UTF-16LE", "ISO-2022-JP"})
    void roundTripsSplitCharactersAndFinishesStatefulEncodings(String name) throws IOException {
        Charset charset = Charset.forName(name);
        String text = name.equals("ISO-2022-JP") ? "A日本語".repeat(32) : "A中文水🌊".repeat(32);
        var reader = new StringReader(text) {
            @Override
            public int read(char[] target, int offset, int length) throws IOException {
                return super.read(target, offset, Math.min(1, length));
            }
        };
        var encoded = new ByteArrayOutputStream();
        var decoded = new StringWriter();
        try (var input = IOUtils.asInputStream(reader, charset);
             var output = IOUtils.asOutputStream(decoded, charset)) {
            int next;
            while ((next = input.read()) != -1) {
                encoded.write(next);
                output.write(next);
                output.flush();
            }
            assertEquals(-1, input.read(new byte[4]));
            assertEquals(0, input.read(new byte[0]));
        }
        assertArrayEquals(text.getBytes(charset), encoded.toByteArray());
        assertEquals(text, decoded.toString());
        assertThrows(IOException.class, reader::read);
    }

    @Test
    void handlesOutputOverflowAndSurrogatePairsAcrossInternalBuffers() throws IOException {
        String text = "a".repeat(4095) + "😃" + "海".repeat(16000) + "Z".repeat(15000);
        var writer = new StringWriter();
        try (var input = new ReaderInputStream(new StringReader(text), UTF_8);
             var output = new WriterOutputStream(writer, UTF_8)) {
            byte[] target = new byte[19];
            assertEquals(0, input.available());
            assertEquals(17, input.read(target, 2, 17));
            assertTrue(input.available() > 0);
            output.write(target, 2, 17);
            output.write(input.readAllBytes());
            assertEquals(0, input.available());
        }
        assertEquals(text, writer.toString());
    }

    @Test
    void rejectsMalformedOrUnmappableCharactersAndStalledReaders() throws IOException {
        try (var input = new ReaderInputStream(new StringReader("x\uD800"), UTF_8)) {
            assertThrows(MalformedInputException.class, input::readAllBytes);
            assertThrows(IOException.class, input::read);
        }
        try (var input = new ReaderInputStream(new StringReader("水"), US_ASCII)) {
            assertThrows(UnmappableCharacterException.class, input::read);
        }
        var stalled = new StringReader("a") {
            @Override
            public int read(char[] target, int offset, int length) {
                return 0;
            }
        };
        try (var input = new ReaderInputStream(stalled, UTF_8)) {
            assertThrows(IOException.class, input::read);
        }
    }

    @Test
    void flushPreservesPartialSequencesAndCloseValidatesTheTail() throws IOException {
        var writer = new StringWriter();
        var output = new WriterOutputStream(writer, UTF_8);
        byte[] chars = "水🌈".getBytes(UTF_8);
        output.write(chars, 0, 4);
        output.flush();
        assertEquals("水", writer.toString());
        output.write(chars, 4, chars.length - 4);
        output.close();
        assertEquals("水🌈", writer.toString());

        var truncated = new WriterOutputStream(new StringWriter() {
            @Override
            public void close() throws IOException {
                throw new IOException("close");
            }
        }, UTF_8);
        truncated.write(0xe2);
        var failure = assertThrows(MalformedInputException.class, truncated::close);
        assertEquals("close", failure.getSuppressed()[0].getMessage());
        truncated.close();
    }

    @Test
    void reportsAnInvalidSequenceOnceAndClosesEvenAfterWriteFailure() throws IOException {
        class Sink extends StringWriter {
            int closes;

            @Override
            public void close() {
                closes++;
            }
        }
        var writer = new Sink();
        var stream = new WriterOutputStream(writer, UTF_8);
        assertThrows(MalformedInputException.class, () -> stream.write(0xff));
        assertThrows(IOException.class, () -> stream.write('x'));
        stream.close();
        stream.close();
        assertEquals(1, writer.closes);
    }

    @Test
    void validatesSlicesAndClosesBothKindsOfAdapterIdempotently() throws IOException {
        var input = new ReaderInputStream(new StringReader(""), UTF_8);
        var output = new WriterOutputStream(new StringWriter(), UTF_8);
        assertThrows(IndexOutOfBoundsException.class, () -> input.read(new byte[1], 1, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> output.write(new byte[1], -1, 1));
        assertEquals(-1, input.read());
        input.close();
        input.close();
        output.close();
        output.close();
        assertThrows(IOException.class, input::read);
        assertThrows(IOException.class, input::available);
        assertThrows(IOException.class, () -> output.write(1));
        assertThrows(IOException.class, output::flush);
    }
}

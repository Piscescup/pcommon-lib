package io.github.piscescup.pcommon.io.reader;

import io.github.piscescup.pcommon.io.exception.LineTooLongException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.*;
import java.nio.charset.MalformedInputException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.US_ASCII;
import static java.nio.file.StandardOpenOption.APPEND;
import static org.junit.jupiter.api.Assertions.*;

class LineReaderTest {
    @Test
    void zeroLengthLinesKeepTheirPhysicalNumbersAcrossConsecutiveSplitSeparators() throws IOException {
        assertThrows(IllegalArgumentException.class, () -> new LineParser(Integer.MIN_VALUE));
        var parser = new LineParser(0, true);
        assertNull(parser.accept('\n'));
        assertEquals(new Line(1, ""), parser.accept('\r'));
        assertEquals(new Line(2, ""), parser.accept('\r'));
        assertNull(parser.accept('\n'));
        assertNull(parser.finish());
        var error = assertThrows(LineTooLongException.class, () -> parser.accept('x'));
        assertEquals(3, error.number());
        assertEquals(0, error.limit());
    }

    @Test
    void readFailureRemainsPrimaryWhenClosingTheBufferedSourceAlsoFails() throws IOException {
        var readFailure = new IOException("read");
        var closeFailure = new IOException("close");
        var source = new BufferedReader(new StringReader("")) {
            @Override
            public int read() throws IOException {
                throw readFailure;
            }

            @Override
            public void close() throws IOException {
                super.close();
                throw closeFailure;
            }
        };
        var reader = LineReader.builder().open(source);
        assertSame(readFailure, assertThrows(IOException.class, reader::readLine));
        assertArrayEquals(new Throwable[]{closeFailure}, readFailure.getSuppressed());
        assertThrows(IOException.class, reader::readLine);
        reader.close();
    }

    @Test
    void closingTheLineStreamReportsTheOriginalCloseErrorOnlyOnce() throws IOException {
        var failure = new IOException("close");
        var source = new BufferedReader(new StringReader("first\nsecond")) {
            @Override
            public void close() throws IOException {
                super.close();
                throw failure;
            }
        };
        var reader = LineReader.builder().open(source);
        var lines = reader.stream();
        var iterator = lines.spliterator();
        assertNull(iterator.trySplit());
        assertTrue(iterator.tryAdvance(line -> assertEquals(new Line(1, "first"), line)));
        assertSame(failure, assertThrows(UncheckedIOException.class, lines::close).getCause());
        assertDoesNotThrow(lines::close);
        assertThrows(IOException.class, reader::readLine);
        reader.close();
    }

    @Test
    void prefixReadFailureRetainsTheFailureToCloseTheInput() {
        var failure = new IOException("prefix");
        var cleanup = new IOException("close");
        var input = new InputStream() {
            @Override
            public int read() throws IOException {
                throw failure;
            }

            @Override
            public void close() throws IOException {
                throw cleanup;
            }
        };
        assertSame(failure, assertThrows(IOException.class, () -> new BomReader(input)));
        assertArrayEquals(new Throwable[]{cleanup}, failure.getSuppressed());
    }

    @ParameterizedTest
    @EnumSource(ByteOrderMark.class)
    void onlyTheFileSignatureIsRemovedAcrossAllReaders(ByteOrderMark mark, @TempDir Path root)
        throws IOException {
        var text = "\uFEFF中\r\n\uFEFF😀\n";
        var file = Files.write(root.resolve("marked"), mark.bytes());
        Files.writeString(file, text, mark.charset(), APPEND);
        var expected = List.of(new Line(1, "\uFEFF中"), new Line(2, "\uFEFF😀"));
        try (var forward = LineReader.open(file);
             var backward = ReverseLineReader.open(file);
             var tailer = FileTailer.builder().charset(mark.charset()).open(file)) {
            assertAll(
                () -> assertEquals(expected, forward.stream().toList()),
                () -> assertEquals(text.lines().toList().reversed(), backward.readLines(3)),
                () -> assertEquals(expected, tailer.poll())
            );
        }
    }

    @ParameterizedTest
    @EnumSource(ByteOrderMark.class)
    void decodesEverySignatureAndPreservesTheRemainingBytes(ByteOrderMark mark, @TempDir Path root)
        throws IOException {
        var bytes = new ByteArrayOutputStream();
        bytes.write(mark.bytes());
        bytes.write("中😀\r\n\nend".getBytes(mark.charset()));
        mark.bytes()[0]++;
        var file = Files.write(root.resolve("message"), bytes.toByteArray());
        try (var reader = BomReader.open(file)) {
            assertEquals(mark, reader.byteOrderMark().orElseThrow());
            assertEquals(mark.charset(), reader.charset());
            var destination = new StringWriter();
            reader.transferTo(destination);
            assertEquals("中😀\r\n\nend", destination.toString());
        }
        try (var reader = LineReader.builder().charset(US_ASCII).skipBlankLines().open(file)) {
            assertEquals(List.of(new Line(1, "中😀"), new Line(3, "end")), reader.stream().toList());
        }
        try (var reader = ReverseLineReader.open(file, US_ASCII)) {
            assertEquals(mark.charset(), reader.charset());
            assertEquals(List.of("end", "", "中😀"), reader.readLines(10));
        }
    }

    @Test
    void preservesShortAndUnmarkedInputsAndRejectsInvalidEncodings() throws IOException {
        assertTrue(ByteOrderMark.detect(new byte[]{(byte) 0xEF, (byte) 0xBB}).isEmpty());
        try (var reader = new BomReader(new ByteArrayInputStream(new byte[]{65}))) {
            assertTrue(reader.byteOrderMark().isEmpty());
            assertTrue(reader.ready());
            assertEquals('A', reader.read());
            assertEquals(-1, reader.read());
        }
        byte[] encoded = {(byte) 0xE9};
        try (var reader = LineReader.builder().charset(ISO_8859_1).open(new ByteArrayInputStream(encoded))) {
            assertEquals(new Line(1, "é"), reader.readLine().orElseThrow());
        }
        try (var reader = LineReader.builder().open(new ByteArrayInputStream(encoded))) {
            var failure = assertThrows(UncheckedIOException.class, () -> reader.stream().toList());
            assertInstanceOf(MalformedInputException.class, failure.getCause());
        }
    }

    @Test
    void closesTheOwnedInputWhenReadingThePrefixFails() {
        var failure = new IOException("prefix");
        var broken = new InputStream() {
            boolean closed;

            @Override
            public int read() throws IOException {
                throw failure;
            }

            @Override
            public void close() {
                closed = true;
            }
        };
        assertSame(failure, assertThrows(IOException.class, () -> new BomReader(broken)));
        assertTrue(broken.closed);
    }

    @Test
    void preservesPhysicalNumbersAndChecksTheLimitBeforeDroppingBlanks() throws IOException {
        var builder = LineReader.builder().skipBlankLines().maxLineLength(2);
        try (var reader = builder.open(new StringReader("\r\n \n😀\rA\r\n   \n"))) {
            assertEquals(new Line(3, "😀"), reader.readLine().orElseThrow());
            assertEquals(new Line(4, "A"), reader.readLine().orElseThrow());
            var failure = assertThrows(LineTooLongException.class, reader::readLine);
            assertEquals(5, failure.number());
            assertEquals(2, failure.limit());
            assertThrows(IOException.class, reader::readLine);
        }
        assertThrows(IllegalArgumentException.class, () -> builder.maxLineLength(-1));
        assertThrows(IllegalArgumentException.class, () -> new Line(0, "bad"));
        try (var reader = builder.maxLineLength(0).open(new StringReader("\n\r\n"))) {
            assertTrue(reader.readLine().isEmpty());
        }
    }

    @Test
    void supportsShortCircuitingAndClosesTheSourceWithTheStream() throws IOException {
        var source = new StringReader("a\nb\n" + "x".repeat(90_000));
        var reader = LineReader.builder().maxLineLength(1).open(source);
        assertEquals(new Line(1, "a"), reader.readLine().orElseThrow());
        try (var lines = reader.stream()) {
            assertEquals(new Line(2, "b"), lines.findFirst().orElseThrow());
        }
        assertThrows(IOException.class, source::read);
        assertThrows(IOException.class, reader::readLine);
    }
}

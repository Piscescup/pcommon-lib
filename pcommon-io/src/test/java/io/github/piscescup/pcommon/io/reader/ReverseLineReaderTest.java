package io.github.piscescup.pcommon.io.reader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.MalformedInputException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static java.nio.charset.StandardCharsets.*;
import static org.junit.jupiter.api.Assertions.*;

class ReverseLineReaderTest {
    @TempDir
    Path root;

    @Test
    void reportsTruncationAfterOpeningInsteadOfReturningAPartialLine() throws IOException {
        var path = Files.writeString(root.resolve("shrinking"), "first\nsecond", US_ASCII);
        try (var reader = ReverseLineReader.open(path, US_ASCII)) {
            assertEquals(US_ASCII, reader.charset());
            Files.writeString(path, "short", US_ASCII);
            assertThrows(EOFException.class, reader::readLine);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "\n", "\r", "\r\n", "\r\n\n", "a", "a\r\n", "\na\n\n", "a\rb\nc\r\n\rd"})
    void matchesForwardReadingWithEverySeparatorAndTrailingBlanks(String text) throws IOException {
        var path = Files.writeString(root.resolve("text"), text);
        var expected = text.lines().toList();
        try (var forward = LineReader.open(path); var reverse = ReverseLineReader.open(path)) {
            assertEquals(expected, forward.stream().map(Line::content).toList());
            assertTrue(forward.readLine().isEmpty());
            assertTrue(reverse.readLines(0).isEmpty());
            assertEquals(expected.reversed(), reverse.readLines(Integer.MAX_VALUE));
            assertTrue(reverse.readLine().isEmpty());
        }
    }

    @Test
    void handlesBlockBoundariesLongLinesAndFixedWidthCodeUnits() throws IOException {
        var path = root.resolve("lines");
        var random = new Random(52);
        var text = new StringBuilder("中😀".repeat(12_000));
        for (int i = 0; i < 1000; i++) {
            text.append(List.of("\r", "\n", "\r\n").get(random.nextInt(3)));
            text.append("ab文😀".repeat(random.nextInt(10)));
        }
        // The last CR and LF are on opposite sides of an 8192-byte UTF-8 block.
        text.append("\r\n").append("x".repeat(8191));
        var expected = text.toString().lines().toList().reversed();
        for (var charset : List.of(UTF_8, UTF_16LE, UTF_16BE, UTF_32LE, UTF_32BE)) {
            Files.writeString(path, text, charset);
            try (var reverse = ReverseLineReader.open(path, charset)) {
                assertEquals(expected.getFirst(), reverse.readLine().orElseThrow());
                assertEquals(expected.subList(1, expected.size()), reverse.readLines(2000));
            }
        }
    }

    @Test
    void onlyDecodesLinesRequestedAndFailsOnMalformedText() throws IOException {
        var file = Files.write(root.resolve("bad"), new byte[]{(byte) 0xFF, 10, 65, 10});
        var reader = ReverseLineReader.open(file);
        try (reader) {
            assertThrows(IllegalArgumentException.class, () -> reader.readLines(-1));
            assertEquals(List.of("A"), reader.readLines(1));
            assertThrows(MalformedInputException.class, reader::readLine);
        }
        assertThrows(IOException.class, reader::readLine);
        Files.write(file, new byte[]{1, 2, 3});
        assertThrows(MalformedInputException.class, () -> ReverseLineReader.open(file, UTF_16));
        assertThrows(MalformedInputException.class, () -> ReverseLineReader.open(file, UTF_32));
        assertThrows(IllegalArgumentException.class, () -> ReverseLineReader.open(file, Charset.forName("Shift_JIS")));
    }

    @Test
    void handlesSingleByteAndBomOnlyFiles() throws IOException {
        var path = Files.write(root.resolve("text"), ByteOrderMark.UTF_8.bytes());
        try (var reader = ReverseLineReader.open(path)) {
            assertTrue(reader.readLine().isEmpty());
        }
        Files.writeString(path, "é\r\na", ISO_8859_1);
        try (var reader = ReverseLineReader.open(path, ISO_8859_1)) {
            var lines = reader.readLines(5);
            assertEquals(List.of("a", "é"), lines);
            assertThrows(UnsupportedOperationException.class, lines::clear);
        }
    }
}

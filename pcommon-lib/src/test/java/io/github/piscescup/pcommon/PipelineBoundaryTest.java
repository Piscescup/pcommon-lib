package io.github.piscescup.pcommon;

import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.exception.LineTooLongException;
import io.github.piscescup.pcommon.io.reader.Line;
import io.github.piscescup.pcommon.io.reader.LineReader;
import io.github.piscescup.pcommon.stream.MoreCollectors;
import io.github.piscescup.pcommon.text.unicode.UnicodeUtils;
import io.github.piscescup.pcommon.util.result.Try;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class PipelineBoundaryTest {
    @ParameterizedTest
    @ValueSource(ints = {1, 3, 8191, 8192})
    void fragmentedUtf8PreservesGraphemesAcrossBomAndLineBoundaries(int fragmentSize) throws IOException {
        String wide = "😀".repeat(4096);
        String accented = "e\u0301".repeat(4096);
        String data = "\uFEFF" + wide + "\r\n\r\n" + accented + "\r👩🏽‍💻";
        var input = new ByteArrayInputStream(data.getBytes(UTF_8)) {
            int closes;

            @Override
            public int read(byte[] bytes, int offset, int length) {
                return super.read(bytes, offset, Math.min(fragmentSize, length));
            }

            @Override
            public void close() {
                closes++;
            }
        };
        try (var lines = LineReader.builder().maxLineLength(8192).skipBlankLines().open(input).stream()) {
            var lengths = lines.map(Line::content).map(UnicodeUtils::graphemeCount)
                    .collect(MoreCollectors.frequencies());
            assertEquals(Map.of(4096, 2L, 1, 1L), lengths);
        }
        assertEquals(1, input.closes);
    }

    @Test
    void aLateOverlongLinePreservesTheOriginalFileAndPhysicalLineNumber(@TempDir Path directory)
            throws Exception {
        var target = Files.writeString(directory.resolve("output.txt"), "previous");
        String body = "ok\r\n\r\n".repeat(4096) + "😀".repeat(4096) + "X";
        var input = new ByteArrayInputStream(body.getBytes(UTF_8));
        var result = Try.of(() -> {
            try (var lines = LineReader.builder().skipBlankLines().maxLineLength(8192).open(input).stream()) {
                return lines.map(Line::content).collect(Collectors.joining("\n"));
            }
        }).map(text -> FileUtils.writeAtomically(target, text));

        var failure = assertThrows(UncheckedIOException.class, result::getOrThrow);
        var cause = assertInstanceOf(LineTooLongException.class, failure.getCause());
        assertEquals(8193, cause.number());
        assertEquals(8192, cause.limit());
        assertEquals("previous", Files.readString(target));
        assertEquals(target, result.recover(error -> FileUtils.writeAtomically(target, "recovered")).getOrThrow());
        assertEquals("recovered", Files.readString(target));
    }
}

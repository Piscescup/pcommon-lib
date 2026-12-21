package io.github.piscescup.pcommon.io.reader;

import io.github.piscescup.pcommon.io.exception.LineTooLongException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.MalformedInputException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static java.nio.charset.StandardCharsets.*;
import static java.nio.file.StandardOpenOption.APPEND;
import static org.junit.jupiter.api.Assertions.*;

class FileTailerTest {
    @TempDir
    Path root;

    @ParameterizedTest
    @ValueSource(strings = {"two", "two-and-more"})
    void detectsInPlaceRegrowthDuringTheLastCallback(String replacement) throws IOException {
        var path = Files.writeString(root.resolve("regrown.log"), "one\n");
        try (var tailer = FileTailer.open(path)) {
            tailer.poll(line -> {
                assertEquals(new Line(1, "one"), line);
                Files.writeString(path, replacement + "\n");
            });
            assertEquals(List.of(new Line(1, replacement)), tailer.poll());
            assertTrue(tailer.poll().isEmpty());
        }
    }

    @Test
    void discardsPartialLinesWhenTheFileIsRewrittenBetweenChunks() throws IOException {
        var path = Files.writeString(root.resolve("large.log"), "A\n" + "x".repeat(20_000) + "old\n");
        String replacement = "y".repeat(20_000) + "new";
        try (var tailer = FileTailer.open(path)) {
            var delivered = new ArrayList<Line>();
            tailer.poll(line -> {
                delivered.add(line);
                Files.writeString(path, "B\n" + replacement + "\n");
            });
            assertEquals(List.of(new Line(1, "A")), delivered);
            assertEquals(List.of(new Line(1, "B"), new Line(2, replacement)), tailer.poll());
            assertTrue(tailer.poll().isEmpty());
        }
    }

    @Test
    void retainsThePreviousSampleAcrossShortAppends() throws IOException {
        String prefix = "x".repeat(80);
        var path = Files.writeString(root.resolve("appends.log"), prefix + "before");
        try (var tailer = FileTailer.open(path)) {
            assertTrue(tailer.poll().isEmpty());
            Files.writeString(path, "\n", APPEND);
            assertEquals(List.of(new Line(1, prefix + "before")), tailer.poll());
            Files.writeString(path, prefix + "change\n");
            assertEquals(List.of(new Line(1, prefix + "change")), tailer.poll());
        }
    }

    @Test
    void readsRegularZipEntriesFromTheBeginningOrEnd() throws IOException {
        var archive = root.resolve("logs.zip");
        try (var zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            zip.putNextEntry(new ZipEntry("app.log"));
            zip.write("one\n".getBytes(UTF_8));
            zip.closeEntry();
        }
        try (var fs = FileSystems.newFileSystem(archive)) {
            Path path = fs.getPath("/app.log");
            try (var tailer = FileTailer.open(path);
                 var atEnd = FileTailer.builder().startAtEnd().open(path)) {
                assertEquals(List.of(new Line(1, "one")), tailer.poll());
                assertTrue(tailer.poll().isEmpty());
                assertTrue(atEnd.poll().isEmpty());
            }
        }
    }

    @Test
    void stoppingAtACompleteLineDoesNotReportMalformedBytesAfterIt() throws IOException {
        var path = Files.write(root.resolve("stop.log"), new byte[]{'o', 'k', '\n', (byte) 0xff});
        try (var tailer = FileTailer.open(path)) {
            var delivered = new ArrayList<Line>();
            tailer.poll(line -> {
                delivered.add(line);
                tailer.close();
            });
            assertEquals(List.of(new Line(1, "ok")), delivered);
        }
        try (var tailer = FileTailer.open(path)) {
            assertThrows(MalformedInputException.class, tailer::poll);
        }
    }

    @Test
    void restartsAtTheBeginningWhenTheFileIsTruncatedDuringDelivery() throws IOException {
        var path = Files.writeString(root.resolve("shrinking.log"), "one\n" + "x".repeat(20_000));
        try (var tailer = FileTailer.open(path)) {
            var delivered = new ArrayList<Line>();
            tailer.poll(line -> {
                delivered.add(line);
                Files.writeString(path, "reset\n");
            });
            assertEquals(List.of(new Line(1, "one")), delivered);
            assertEquals(List.of(new Line(1, "reset")), tailer.poll());
            assertTrue(tailer.poll().isEmpty());
        }
    }

    @Test
    void detectsRotationEvenWhenTheReplacementIsLonger() throws IOException {
        var path = Files.writeString(root.resolve("rotate.log"), "old\nunfinished");
        try (var tailer = FileTailer.open(path)) {
            assertEquals(List.of(new Line(1, "old")), tailer.poll());
            Files.move(path, root.resolve("rotate.log.1"));
            Files.writeString(path, "replacement file\nnext\n");
            assertEquals(List.of(new Line(1, "replacement file"), new Line(2, "next")), tailer.poll());
        }
    }

    @Test
    void followsAnAppendMadeDuringThePreviousCallbackWithoutReadingPastClose() throws Exception {
        var path = Files.writeString(root.resolve("follow.log"), "first\n");
        var tailer = FileTailer.builder().pollInterval(Duration.ofMillis(1)).open(path);
        var task = new FutureTask<List<Line>>(() -> {
            var delivered = new ArrayList<Line>();
            tailer.follow(line -> {
                delivered.add(line);
                if (delivered.size() == 1) {
                    Files.writeString(path, "second\nignored\n" + "x".repeat(20_000), APPEND);
                } else {
                    tailer.close();
                }
            });
            return delivered;
        });
        try (tailer) {
            Thread.startVirtualThread(task);
            assertEquals(List.of(new Line(1, "first"), new Line(2, "second")), task.get(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void startAtEndSkipsABomOnlyFileAndAnUnterminatedHistory() throws IOException {
        var path = Files.write(root.resolve("history.log"), ByteOrderMark.UTF_16LE.bytes());
        try (var tailer = FileTailer.builder().charset(UTF_16).startAtEnd().open(path)) {
            Files.writeString(path, "新\n", UTF_16LE, APPEND);
            assertEquals(List.of(new Line(1, "新")), tailer.poll());
        }
        Files.writeString(path, "x".repeat(200));
        try (var tailer = FileTailer.builder().startAtEnd().open(path)) {
            Files.writeString(path, "tail\n", APPEND);
            assertEquals(List.of(new Line(1, "tail")), tailer.poll());
        }
    }

    @Test
    void retainsSplitCharactersAndAnUnterminatedLineAcrossPolls() throws IOException {
        Path log = root.resolve("app.log");
        try (var tailer = FileTailer.open(log)) {
            assertTrue(tailer.poll().isEmpty());
            byte[] bytes = "\uFEFF中😀\r\n\nabc".getBytes(UTF_8);
            Files.write(log, Arrays.copyOf(bytes, 4));
            assertTrue(tailer.poll().isEmpty());
            Files.write(log, Arrays.copyOfRange(bytes, 4, 8), APPEND);
            assertTrue(tailer.poll().isEmpty());
            Files.write(log, Arrays.copyOfRange(bytes, 8, 11), APPEND);
            assertEquals(List.of(new Line(1, "中😀")), tailer.poll());
            Files.write(log, Arrays.copyOfRange(bytes, 11, bytes.length), APPEND);
            assertEquals(List.of(new Line(2, "")), tailer.poll());
            assertTrue(tailer.poll().isEmpty());
            Files.writeString(log, "def\n", APPEND);
            assertEquals(List.of(new Line(3, "abcdef")), tailer.poll());
        }
    }

    @Test
    void skipsExistingBytesAndRestartsForTruncationRotationAndMissingFiles() throws IOException {
        var path = Files.writeString(root.resolve("app.log"), "old\n");
        try (var tailer = FileTailer.builder().startAtEnd().open(path)) {
            assertTrue(tailer.poll().isEmpty());
            Files.writeString(path, "a\nx", APPEND);
            assertEquals(List.of(new Line(1, "a")), tailer.poll());
            Files.writeString(path, "b\n");
            assertEquals(List.of(new Line(1, "b")), tailer.poll());
            Files.writeString(path, "rewritten without first polling at length zero\n");
            assertEquals(new Line(1, "rewritten without first polling at length zero"), tailer.poll().getFirst());
            Files.move(path, root.resolve("app.log.1"));
            Files.writeString(path, "fresh\n");
            assertEquals(List.of(new Line(1, "fresh")), tailer.poll());
            Files.delete(path);
            assertTrue(tailer.poll().isEmpty());
            Files.writeString(path, "again\n");
            assertEquals(List.of(new Line(1, "again")), tailer.poll());
        }
    }

    @Test
    void startAtEndConsumesOnlyTheLfCompletingAnExistingCarriageReturn() throws IOException {
        var file = Files.writeString(root.resolve("app.log"), "old\r");
        try (var tailer = FileTailer.builder().startAtEnd().open(file)) {
            assertTrue(tailer.poll().isEmpty());
            Files.writeString(file, "\n\nnew\r\n", APPEND);
            assertEquals(List.of(new Line(1, ""), new Line(2, "new")), tailer.poll());
        }
    }

    @ParameterizedTest
    @CsvSource({"UTF-16, UTF-16LE", "UTF-16, UTF-16BE", "UTF-32, UTF-32LE", "UTF-32, UTF-32BE"})
    void startAtEndRetainsByteOrderAndCrAcrossTheBoundary(Charset charset, Charset encoding) throws IOException {
        var file = Files.writeString(root.resolve("app.log"), "\uFEFF" + "old".repeat(50) + "\r", encoding);
        try (var tailer = FileTailer.builder().charset(charset).startAtEnd().maxLineLength(4).open(file)) {
            Files.writeString(file, "\n新😀\n", encoding, APPEND);
            assertEquals(List.of(new Line(1, "新😀")), tailer.poll());
            Files.writeString(file, "\uFEFFnew\n", encoding, APPEND);
            assertEquals(List.of(new Line(2, "\uFEFFnew")), tailer.poll());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {30, 31, 10_000})
    void startAtEndRestoresShiftStateBeforeTheTailSample(int count) throws IOException {
        var charset = Charset.forName("ISO-2022-JP");
        String history = "東".repeat(count);
        byte[] encoded = (history + "京\r\nnext\n").getBytes(charset);
        // Split one encoded stream after the JIS escape sequence and complete double-byte characters.
        int boundary = 3 + 2 * count;
        var file = Files.write(root.resolve("app.log"), Arrays.copyOf(encoded, boundary));
        assertEquals(history, Files.readString(file, charset));
        try (var tailer = FileTailer.builder().charset(charset).startAtEnd().maxLineLength(4).open(file)) {
            Files.write(file, Arrays.copyOfRange(encoded, boundary, boundary + 1), APPEND);
            assertTrue(tailer.poll().isEmpty());
            Files.write(file, Arrays.copyOfRange(encoded, boundary + 1, encoded.length), APPEND);
            assertEquals(List.of(new Line(1, "京"), new Line(2, "next")), tailer.poll());
        }
    }

    @Test
    void replayPreservesTrailingCrAndRestoresStrictDecodingForNewBytes() throws IOException {
        var charset = Charset.forName("ISO-2022-JP");
        var file = Files.writeString(root.resolve("stateful.log"), "東".repeat(100) + "\r", charset);
        try (var tailer = FileTailer.builder().charset(charset).startAtEnd().open(file)) {
            Files.writeString(file, "\nnew\n", charset, APPEND);
            assertEquals(List.of(new Line(1, "new")), tailer.poll());
            Files.write(file, new byte[]{(byte) 0xff}, APPEND);
            assertThrows(MalformedInputException.class, tailer::poll);
        }
    }

    @Test
    void startAtEndIgnoresHistoricalMalformedBytesButRejectsNewOnes() throws IOException {
        var file = Files.write(root.resolve("app.log"), new byte[]{(byte) 0xff, '\r'});
        try (var tailer = FileTailer.builder().startAtEnd().open(file)) {
            Files.writeString(file, "\nok\n", APPEND);
            assertEquals(List.of(new Line(1, "ok")), tailer.poll());
            Files.write(file, new byte[]{(byte) 0xff}, APPEND);
            assertThrows(MalformedInputException.class, tailer::poll);
        }
    }

    @ParameterizedTest
    @CsvSource({"UTF-16, UTF-16LE", "UTF-16, UTF-16BE", "UTF-32, UTF-32LE", "UTF-32, UTF-32BE",
        "x-UTF-16LE-BOM, UTF-16LE", "X-UTF-32LE-BOM, UTF-32LE", "X-UTF-32BE-BOM, UTF-32BE"})
    void byteByBytePollingSkipsOnlyTheInitialBom(Charset charset, Charset encoding) throws IOException {
        var file = Files.createFile(root.resolve("app.log"));
        try (var tailer = FileTailer.builder().charset(charset).startAtEnd().open(file)) {
            var lines = new ArrayList<Line>();
            for (byte b : "\uFEFF\uFEFFa\r\n水😀\n".getBytes(encoding)) {
                Files.write(file, new byte[]{b}, APPEND);
                tailer.poll(lines::add);
            }
            assertEquals(List.of(new Line(1, "\uFEFFa"), new Line(2, "水😀")), lines);
        }
    }

    @Test
    void replacementResetsBothByteOrderAndCarriageReturnState() throws IOException {
        var file = Files.writeString(root.resolve("app.log"), "\uFEFFold\r", UTF_16LE);
        try (var tailer = FileTailer.builder().charset(UTF_16).startAtEnd().open(file)) {
            Files.writeString(file, "\uFEFF\n新\n", UTF_16BE);
            assertEquals(List.of(new Line(1, ""), new Line(2, "新")), tailer.poll());
        }
    }

    @Test
    void streamsLargeAppendsInAnExplicitEncoding() throws IOException {
        Path file = root.resolve("log");
        String text = "ab😀".repeat(4_500);
        try (var tailer = FileTailer.builder().charset(UTF_16LE).startAtEnd().open(file)) {
            Files.writeString(file, text + "\r\n2\n", UTF_16LE);
            assertEquals(List.of(new Line(1, text), new Line(2, "2")), tailer.poll());
        }
    }

    @Test
    void reportsMalformedInputAndLengthOverflowWithoutReusingTheBrokenDecoder() throws IOException {
        var path = Files.writeString(root.resolve("app.log"), "ab");
        try (var tailer = FileTailer.builder().maxLineLength(2).open(path)) {
            assertTrue(tailer.poll().isEmpty());
            Files.writeString(path, "c", APPEND);
            assertThrows(LineTooLongException.class, tailer::poll);
            assertThrows(IOException.class, tailer::poll);
        }
        Files.write(path, new byte[]{(byte) 0xff});
        try (var tailer = FileTailer.open(path)) {
            assertThrows(MalformedInputException.class, tailer::poll);
        }
        assertThrows(IOException.class, () -> FileTailer.builder().startAtEnd().open(root));
        assertThrows(IllegalArgumentException.class, () -> FileTailer.builder().maxLineLength(-1));
        assertThrows(IllegalArgumentException.class, () -> FileTailer.builder().pollInterval(Duration.ZERO));
    }

    @Test
    void closesAPollingFollowerPromptlyAndRejectsConcurrentUse() throws Exception {
        var path = Files.writeString(root.resolve("app.log"), "ready\n");
        var tailer = FileTailer.builder().pollInterval(Duration.ofHours(1)).open(path);
        var received = new CountDownLatch(1);
        var task = new FutureTask<Void>(() -> {
            tailer.follow(line -> {
                assertEquals("ready", line.content());
                received.countDown();
            });
            return null;
        });
        try (tailer) {
            Thread.startVirtualThread(task);
            assertTrue(received.await(5, TimeUnit.SECONDS));
            assertThrows(IllegalStateException.class, tailer::poll);
        }
        task.get(5, TimeUnit.SECONDS);
        assertThrows(IOException.class, tailer::poll);
    }

    @Test
    void permitsStoppingFromACallbackAndPropagatesListenerFailures() throws Exception {
        var file = Files.writeString(root.resolve("log"), "a\nb\n");
        var tailer = FileTailer.open(file);
        tailer.follow(line -> {
            assertEquals("a", line.content());
            tailer.close();
        });
        var error = new IOException("callback failed");
        try (var broken = FileTailer.open(file)) {
            assertSame(error, assertThrows(IOException.class, () -> broken.poll(_ -> {
                throw error;
            })));
            assertThrows(IOException.class, broken::poll);
        }
    }
}

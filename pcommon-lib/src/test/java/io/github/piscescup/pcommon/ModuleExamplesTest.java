package io.github.piscescup.pcommon;

import io.github.piscescup.pcommon.collect.ListUtils;
import io.github.piscescup.pcommon.contract.Builder;
import io.github.piscescup.pcommon.function.failable.FailableFunction;
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.stream.MoreCollectors;
import io.github.piscescup.pcommon.stream.MoreGatherers;
import io.github.piscescup.pcommon.text.split.Splitter;
import io.github.piscescup.pcommon.text.unicode.UnicodeUtils;
import io.github.piscescup.pcommon.util.result.Try;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Executable examples for the README, compiled against the aggregate dependency. */
class ModuleExamplesTest {
    @Test
    void mergeOverlappingBookings() {
        var morning = Range.closedOpen(9, 12);
        assertTrue(morning.contains(9));
        assertFalse(morning.contains(12));

        var merged = Stream.of(morning, Range.closedOpen(11, 14), Range.closedOpen(15, 17))
                .gather(MoreGatherers.collapse(Range::overlaps, Range::span))
                .toList();
        assertEquals(List.of(Range.closedOpen(9, 14), Range.closedOpen(15, 17)), merged);
    }

    @Test
    void buildAnEndpoint() {
        Builder<String> host = () -> "localhost";
        Builder<Integer> port = () -> 8080;
        var endpoint = host.zip(port, (h, p) -> h + ":" + p);
        assertEquals("localhost:8080", endpoint.build());
    }

    @Test
    void readAPortOrUseTheDefault(@TempDir Path directory) throws IOException {
        Files.writeString(directory.resolve("port.txt"), " 443\n");
        FailableFunction<String, Path, IOException> locate = directory::resolve;
        var read = locate.andThenTry(Files::readString).andThen(String::trim);
        assertEquals("443", read.applyOrThrow("port.txt"));

        Try<Integer> port = Try.of(() -> read.applyOrThrow("port.txt")).map(Integer::parseInt);
        assertEquals(443, port.getOrElse(8080));
        assertEquals(8080, Try.of(() -> read.applyOrThrow("missing.txt"))
                .map(Integer::parseInt).getOrElse(8080));
    }

    @Test
    void keepJoinedEmojiIntact() {
        assertEquals("👩‍💻", UnicodeUtils.substringByGraphemes("A👩‍💻B", 1, 2));
    }

    @Test
    void keepTheFirstEventForEachUser() {
        record Event(int userId, String action) {}
        var events = List.of(new Event(7, "login"), new Event(5, "open"), new Event(7, "logout"));
        var first = ListUtils.distinctBy(events, Event::userId);
        assertEquals(List.of(events.get(0), events.get(1)), first);
    }

    @Test
    void findTheTwoLargestIncreases() {
        var gaps = Stream.of(10, 15, 23, 30)
                .gather(MoreGatherers.pairwise((previous, current) -> current - previous))
                .collect(MoreCollectors.topK(2));
        assertEquals(List.of(8, 7), gaps);
    }

    @Test
    void reportInvalidInputWithoutLosingLaterValues() throws Exception {
        record Item(long position, String text, Try<Integer> result) {}
        var items = Splitter.on(',').trimResults().splitToStream("80, bad, 443")
                .gather(MoreGatherers.mapIndexed((i, text) ->
                        new Item(i + 1, text, Try.of(() -> Integer.parseInt(text)))))
                .toList();
        assertEquals(80, items.getFirst().result().getOrThrow());
        assertEquals(2, items.get(1).position());
        assertEquals("bad", items.get(1).text());
        assertThrows(NumberFormatException.class, items.get(1).result()::getOrThrow);
        assertEquals(443, items.getLast().result().getOrThrow());
    }
}

package io.github.piscescup.pcommon.stream;

import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static io.github.piscescup.pcommon.stream.MoreGatherers.*;
import static io.github.piscescup.pcommon.stream.StreamUtils.mergeSorted;
import static org.junit.jupiter.api.Assertions.*;

class MergeAndGatherTest {
    @Test
    void stablyMergesBySourceOrderWithNullsAndEmptyInputs() {
        record Key(int number, String label) {}
        var a = new Key(1, "a");
        var b = new Key(1, "b");
        var c = new Key(1, "c");
        var d = new Key(2, "d");
        var order = Comparator.nullsFirst(Comparator.comparingInt(Key::number));
        var inputs = List.of(Stream.<Key>empty(), Stream.of(null, a, b, d).parallel(), Stream.of(null, c));
        try (var merged = mergeSorted(inputs, order)) {
            assertFalse(merged.isParallel());
            assertEquals(Arrays.asList(null, null, a, b, c, d), merged.toList());
        }
        assertEquals(List.of(), mergeSorted(List.of(), Integer::compare).toList());
        assertEquals(List.of(5, 4, 3, 2, 1),
            mergeSorted(List.of(Stream.of(5, 1), Stream.of(4, 3, 2)), Comparator.reverseOrder()).toList());
    }

    @Test
    void readsOneHeadPerInputAndDefersReplenishmentUntilDemand() {
        var reads = new AtomicInteger();
        var closed = new ArrayList<Integer>();
        var inputs = IntStream.range(0, 3).mapToObj(i ->
            Stream.iterate(i, x -> x + 3).peek(_ -> reads.incrementAndGet()).onClose(() -> closed.add(i))).toList();
        try (var merged = mergeSorted(inputs, Integer::compare)) {
            assertEquals(0, reads.get());
            assertEquals(IntStream.range(0, 7).boxed().toList(), merged.limit(7).toList());
            assertEquals(9, reads.get());
        }
        assertEquals(List.of(0, 1, 2), closed);
        var count = new AtomicInteger();
        var many = IntStream.range(0, 12000).mapToObj(i -> Stream.of(i).onClose(count::incrementAndGet)).toList();
        mergeSorted(many, Integer::compare).close();
        assertEquals(many.size(), count.get());
    }

    @Test
    void closesEveryInputOnOpenFailureAndPreservesCloseExceptions() {
        var closed = new AtomicInteger();
        var repeated = Stream.of(1).onClose(closed::incrementAndGet);
        var last = Stream.of(2).onClose(closed::incrementAndGet);
        assertThrows(IllegalStateException.class, () -> mergeSorted(List.of(repeated, repeated, last), Integer::compare));
        assertEquals(2, closed.get());
        var first = new IllegalStateException("first");
        var second = new AssertionError("second");
        var merged = mergeSorted(List.of(failingClose(first), failingClose(first),
            Stream.of(3).onClose(() -> { throw second; })), Integer::compare);
        assertSame(first, assertThrows(IllegalStateException.class, merged::close));
        assertArrayEquals(new Throwable[]{second}, first.getSuppressed());
        var errors = mergeSorted(List.of(Stream.of(1).onClose(() -> { throw second; })), Integer::compare);
        assertSame(second, assertThrows(AssertionError.class, errors::close));
        assertThrows(NullPointerException.class, () -> mergeSorted(List.of(), null));
        assertThrows(NullPointerException.class, () -> mergeSorted(Collections.singletonList(null), Integer::compare));
    }

    private static Stream<Integer> failingClose(RuntimeException failure) {
        return Stream.of(1).onClose(() -> { throw failure; });
    }

    @Test
    void dropsUntilOneBoundaryAndNeverTestsTheRemainingSuffix() {
        var checks = new AtomicInteger();
        assertEquals(List.of(2, 1, 3), Stream.of(1, 2, 1, 3).parallel().gather(dropUntil(i -> {
            checks.incrementAndGet();
            return i == 2;
        })).toList());
        assertEquals(2, checks.get());
        assertEquals(List.of(1, 3), Stream.of(1, 2, 1, 3).gather(dropUntilInclusive(i -> i == 2)).toList());
        assertEquals(List.of(), Stream.of("a").gather(dropUntil(String::isEmpty)).toList());
        assertEquals(List.of(), Stream.of("x").gather(dropUntilInclusive(_ -> true)).toList());
        assertEquals(Arrays.asList(null, "b"), Stream.of("a", null, "b").gather(dropUntil(Objects::isNull)).toList());
        assertThrows(NullPointerException.class, () -> dropUntil(null));
        assertThrows(NullPointerException.class, () -> dropUntilInclusive(null));
    }

    @Test
    void flattensIndexedStreamsAndClosesNestedSourcesOnShortCircuitAndFailure() {
        var closed = new AtomicInteger();
        var words = Stream.of("a", null, "c").parallel().gather(flatMapIndexed((word, index) ->
            word == null ? null : Stream.of(word, word + index).parallel().onClose(closed::incrementAndGet))).toList();
        assertEquals(List.of("a", "a0", "c", "c2"), words);
        assertEquals(2, closed.get());

        var calls = new AtomicInteger();
        var shortResult = Stream.of(10, 20).gather(flatMapIndexed((value, index) -> {
            calls.incrementAndGet();
            return Stream.iterate(value, x -> x + 1).limit(1000).onClose(closed::incrementAndGet);
        })).limit(3).toList();
        assertEquals(List.of(10, 11, 12), shortResult);
        assertEquals(1, calls.get());
        assertEquals(3, closed.get());
        assertThrows(IllegalStateException.class, () -> Stream.of(1).gather(flatMapIndexed((value, index) ->
            Stream.of(value).onClose(closed::incrementAndGet))).forEach(_ -> {
                throw new IllegalStateException();
            }));
        assertEquals(4, closed.get());
        assertThrows(NullPointerException.class, () -> flatMapIndexed(null));
    }

    @Test
    void nestedFlatMapStopsProducingAtTheDownstreamLimit() {
        var consumed = new AtomicInteger();
        var mapped = Stream.of("a").gather(flatMapIndexed((value, index) -> Stream.of(value)
            .flatMap(_ -> IntStream.range(0, 10000).boxed().peek(_ -> consumed.incrementAndGet()))));
        assertEquals(List.of(0, 1), mapped.limit(2).toList());
        assertEquals(2, consumed.get());
    }
}

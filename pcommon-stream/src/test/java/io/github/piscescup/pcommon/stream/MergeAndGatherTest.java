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
    void firstResultDoesNotDrainFlatMapExpansionsOrReadTheSecondValue() {
        var reads = new AtomicInteger();
        var closed = new AtomicInteger();
        var first = Stream.of(0).flatMap(_ -> IntStream.range(0, 10_000).boxed()
            .onClose(closed::incrementAndGet)).peek(_ -> reads.incrementAndGet());
        var second = Stream.of(20_000).flatMap(n -> Stream.of(n, n + 1).onClose(closed::incrementAndGet))
            .peek(value -> {
                if (value > 20_000) fail("read past the head");
            });
        try (var merged = mergeSorted(List.of(first, second), Integer::compare)) {
            assertEquals(0, reads.get());
            assertEquals(0, merged.findFirst().orElseThrow());
            assertEquals(1, reads.get());
            assertEquals(2, closed.get(), "findFirst should unwind both nested streams before close");
        }
        assertEquals(2, closed.get());
    }

    @Test
    void cancellingInsideMapMultiDoesNotLookLikeABusinessException() {
        var calls = new AtomicInteger();
        var input = Stream.of("1", "2").<Integer>mapMulti((text, sink) -> {
            calls.incrementAndGet();
            try {
                sink.accept(Integer.parseInt(text));
            } catch (Exception failure) {
                throw new IllegalStateException("Invalid number " + text, failure);
            }
        });
        try (var merged = mergeSorted(List.of(input, Stream.of(10)), Integer::compare)) {
            assertEquals(1, merged.findFirst().orElseThrow());
        }
        assertEquals(1, calls.get());
    }

    @Test
    void aSecondPushAfterCancellationCannotPublishAnotherHeadOrWaitForDemand() {
        var finished = new AtomicInteger();
        var input = Stream.of(1).<Integer>mapMulti((value, sink) -> {
            try {
                sink.accept(value);
            } catch (Throwable ignored) {
                // Even an upstream that catches the cancellation signal may try to emit again.
                sink.accept(value + 1);
            } finally {
                finished.incrementAndGet();
            }
        });
        try (var merged = mergeSorted(List.of(input), Integer::compare)) {
            assertEquals(1, merged.iterator().next());
        }
        assertEquals(1, finished.get(), "close must wait for the traversal to unwind");
    }

    @Test
    void parallelConversionDoesNotMaterializeAnInfiniteFlatMap() {
        var reads = new AtomicInteger();
        var input = Stream.of(0).flatMap(n -> Stream.iterate(n, i -> i + 1)).peek(_ -> {
            if (reads.incrementAndGet() > 3) fail("read beyond limit");
        });
        try (var merged = mergeSorted(List.of(input, Stream.of(10)), Integer::compare)) {
            assertEquals(List.of(0, 1, 2), merged.parallel().limit(3).toList());
            assertEquals(3, reads.get());
        }
    }

    @Test
    void resumesOnlyTheWinningFlatMapAndPropagatesFailuresWhenRequested() {
        var error = new IllegalStateException("later");
        var first = Stream.of(0, 4).flatMap(n -> Stream.of(n, n + 2));
        var second = Stream.of(1).flatMap(n -> Stream.of(n, n + 2, n + 4)).peek(value -> {
            if (value == 5) throw error;
        });
        try (var merged = mergeSorted(List.of(first, second), Integer::compare)) {
            var iterator = merged.iterator();
            for (int i = 0; i < 4; i++) assertEquals(i, iterator.next());
            assertSame(error, assertThrows(IllegalStateException.class, iterator::hasNext));
        }
    }

    @Test
    void mergesUnsizedInputsToExhaustionWithEmptyExpansionsAndNulls() {
        var empty = Stream.<Integer>of(0).filter(_ -> false);
        var left = Stream.of(0, 2).flatMap(n -> n == 0 ? Stream.of(null, 0) : Stream.of(n));
        var right = Stream.of(1, 3).flatMap(Stream::of);
        try (var merged = mergeSorted(List.of(empty, left, right, Stream.of(4)), Comparator.nullsFirst(Integer::compare))) {
            assertEquals(Arrays.asList(null, 0, 1, 2, 3, 4), merged.toList());
        }
    }

    @Test
    void closesAPartiallyTraversedExpansionWithoutRequestingMoreElements() {
        var closed = new ArrayList<String>();
        var input = Stream.of(0).flatMap(_ -> Stream.of(1, 2).peek(n -> {
            if (n == 2) fail("read past the requested value");
        }).onClose(() -> closed.add("inner"))).onClose(() -> closed.add("outer"));
        try (var merged = mergeSorted(List.of(input), Integer::compare)) {
            assertEquals(1, merged.iterator().next());
            assertTrue(closed.isEmpty());
        }
        assertEquals(List.of("inner", "outer"), closed);
    }

    @Test
    void retainsComparisonFailureWhenCancelledFlatMapsAlsoFailToClose() {
        var comparison = new IllegalArgumentException("comparison");
        var left = new IllegalStateException("left");
        var right = new AssertionError("right");
        var inputs = List.of(Stream.of(0).flatMap(_ -> failingClose(left)),
            Stream.of(0).flatMap(_ -> Stream.of(2).onClose(() -> { throw right; })));
        try (var merged = mergeSorted(inputs, (_, _) -> { throw comparison; })) {
            assertSame(comparison, assertThrows(IllegalArgumentException.class, merged::findFirst));
            assertArrayEquals(new Throwable[]{left, right}, comparison.getSuppressed());
        }
    }

    @Test
    void stopsEverySuspendedInputOnDownstreamFailure() {
        var closed = new AtomicInteger();
        var inputs = IntStream.range(0, 3).mapToObj(n -> Stream.of(n).flatMap(value ->
            Stream.of(value, value + 3).onClose(closed::incrementAndGet))).toList();
        var failure = new AssertionError("downstream");
        try (var merged = mergeSorted(inputs, Integer::compare)) {
            assertSame(failure, assertThrows(AssertionError.class, () -> merged.forEach(_ -> { throw failure; })));
            assertEquals(3, closed.get());
        }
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

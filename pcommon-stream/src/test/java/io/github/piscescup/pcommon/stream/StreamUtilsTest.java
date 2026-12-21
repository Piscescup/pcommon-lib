package io.github.piscescup.pcommon.stream;

import io.github.piscescup.pcommon.lang.pair.Pair;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;

class StreamUtilsTest {
    @Test
    void zipCannotSplitItsInputsOutOfStep() {
        var output = new ArrayList<Integer>();
        try (var zipped = StreamUtils.zip(Stream.of(1, 2, 3), Stream.of(10, 20), Integer::sum)) {
            var iterator = zipped.spliterator();
            assertNull(iterator.trySplit());
            assertTrue(iterator.tryAdvance(output::add));
            assertNull(iterator.trySplit());
            iterator.forEachRemaining(output::add);
        }
        assertEquals(List.of(11, 22), output);
    }

    @Test
    void zipsMatchingPositionsAndPreservesNullComponents() {
        var pairs = StreamUtils.zip(Stream.of("a", null, "c"), Stream.of(null, 2));
        assertEquals(List.of(Pair.of("a", null), Pair.of(null, 2)), pairs.toList());
        assertTrue(StreamUtils.zip(Stream.empty(), Stream.of(1)).toList().isEmpty());
        assertTrue(StreamUtils.zip(Stream.of(1), Stream.empty()).toList().isEmpty());
        var mapped = StreamUtils.zip(Stream.of(1, 2), Stream.of(3, 4), (a, b) -> a == 1 ? null : a + b);
        assertEquals(Arrays.asList(null, 6), mapped.toList());
    }

    @Test
    void zipsThreeToFiveStreamsInArgumentOrderUpToTheShortestInput() {
        var three = StreamUtils.zip(Stream.of("a", "b"), Stream.of(1), Stream.of("x", "y"),
            (a, b, c) -> a + b + c);
        assertEquals(List.of("a1x"), three.toList());

        var four = StreamUtils.zip(Stream.of("a", "b"), Stream.of(1, 2), Stream.of("x", "y"), Stream.of(3, 4, 5),
            (a, b, c, d) -> a + b + c + d);
        assertEquals(List.of("a1x3", "b2y4"), four.toList());

        var five = StreamUtils.zip(Stream.of("a", "b"), Stream.of(1, 2), Stream.of("x"), Stream.of(3, 4),
            Stream.of("!", "?"), (a, b, c, d, e) -> a + b + c + d + e);
        assertEquals(List.of("a1x3!"), five.toList());
    }

    @Test
    void pullsOnlyTheRequestedPrefixFromInfiniteInputs() {
        var seen = new ArrayList<Integer>();
        var zipped = StreamUtils.zip(guardedSequence(2).peek(seen::add), guardedSequence(2), Integer::sum);
        assertTrue(seen.isEmpty());
        assertEquals(List.of(2, 4), zipped.limit(2).toList());
        assertEquals(List.of(1, 2), seen);

        var interleaved = StreamUtils.interleave(guardedSequence(2), guardedSequence(1));
        assertEquals(List.of(1, 1, 2), interleaved.limit(3).toList());
    }

    @Test
    void stopsAtKnownZipLengthsWithoutReadingAnExtraElement() {
        assertTrue(StreamUtils.zip(guardedSequence(0), Stream.empty()).toList().isEmpty());
        var result = StreamUtils.zip(guardedSequence(2), Stream.of(10, 20), Integer::sum);
        assertEquals(List.of(11, 22), result.toList());
        var unknown = Stream.of(4, 5, 6).filter(n -> n < 6);
        assertEquals(List.of(5, 7), StreamUtils.zip(guardedSequence(3), unknown, Integer::sum).toList());
    }

    @Test
    void shortestZipInputStopsAnExpansionWithoutRequestingAnotherElement() {
        var closed = new AtomicInteger();
        var input = Stream.of(0).flatMap(_ -> guardedSequence(1).onClose(closed::incrementAndGet));
        try (var result = StreamUtils.zip(input, Stream.of(10), Integer::sum)) {
            assertEquals(List.of(11), result.toList());
            assertEquals(1, closed.get());
        }
        assertEquals(1, closed.get());
    }

    @Test
    void interleaveStopsAtTheFirstElementOfAnExpansionAndLeavesTheOtherInputUntouched() {
        var closed = new AtomicInteger();
        var left = Stream.of(0).flatMap(_ -> guardedSequence(1).onClose(closed::incrementAndGet));
        try (var result = StreamUtils.interleave(left, guardedSequence(0))) {
            assertEquals(1, result.findFirst().orElseThrow());
            assertEquals(1, closed.get());
        }
    }

    @Test
    void productOnlyConsumesTheRequestedColumnsOfAnExpansion() {
        var closed = new AtomicInteger();
        var columns = Stream.of(0).flatMap(_ -> guardedSequence(2).onClose(closed::incrementAndGet));
        try (var result = StreamUtils.cartesianProduct(Stream.of(10, 20), columns, Integer::sum)) {
            assertEquals(List.of(11, 12), result.parallel().limit(2).toList());
            assertEquals(1, closed.get());
        }
    }

    @Test
    void emptyColumnsStopASuspendedRow() {
        var closed = new AtomicInteger();
        var rows = Stream.of(0).flatMap(_ -> guardedSequence(1).onClose(closed::incrementAndGet));
        try (var product = StreamUtils.cartesianProduct(rows, Stream.of(1).filter(_ -> false))) {
            assertTrue(product.toList().isEmpty());
            assertEquals(1, closed.get());
        }
    }

    @Test
    void repeatedProbesDoNotSkipABufferedNull() {
        var values = Stream.of(0).flatMap(_ -> Stream.of(null, 1));
        try (var result = StreamUtils.interleave(values, Stream.of(2))) {
            assertEquals(Arrays.asList(null, 2, 1), result.toList());
        }
    }

    @Test
    void closingPartiallyTraversedZipUnwindsTheExpansionBeforeTheSource() {
        var closed = new ArrayList<String>();
        var left = Stream.of(0).flatMap(_ -> guardedSequence(1).onClose(() -> closed.add("inner")))
            .onClose(() -> closed.add("left"));
        try (var result = StreamUtils.zip(left, Stream.of(10, 20).onClose(() -> closed.add("right")), Integer::sum)) {
            assertEquals(11, result.iterator().next());
            assertTrue(closed.isEmpty());
        }
        assertEquals(List.of("inner", "left", "right"), closed);
    }

    @Test
    void failedZipMapperStopsBothExpansionsAndKeepsCloseFailuresSuppressed() {
        var primary = new IllegalArgumentException("mapper");
        var close = new IllegalStateException("close");
        var closed = new AtomicInteger();
        var a = Stream.of(1).flatMap(_ -> Stream.of(1, 2).onClose(() -> { throw close; }));
        var b = Stream.of(1).flatMap(_ -> Stream.of(3, 4).onClose(closed::incrementAndGet));
        try (var result = StreamUtils.zip(a, b, (_, _) -> { throw primary; })) {
            assertSame(primary, assertThrows(IllegalArgumentException.class, result::toList));
            assertArrayEquals(new Throwable[]{close}, primary.getSuppressed());
            assertEquals(1, closed.get());
        }
    }

    @Test
    void composesSourcesGatherersAndCollectorsInEncounterOrder() {
        var gaps = StreamUtils.zip(Stream.of(10, 14, 21, 27).parallel(), Stream.of(0, 1, 2, 3), Integer::sum)
            .gather(MoreGatherers.pairwise((previous, current) -> current - previous))
            .collect(MoreCollectors.topK(2));
        assertEquals(List.of(8, 7), gaps);
    }

    @Test
    void alternatesFromTheLeftAndAppendsEitherRemainder() {
        assertEquals(Arrays.asList(1, null, 2, 3),
            StreamUtils.interleave(Stream.of(1, 2, 3), Stream.of((Integer) null)).toList());
        assertEquals(List.of(1, 2, 3, 4),
            StreamUtils.interleave(Stream.of(1), Stream.of(2, 3, 4)).toList());
        assertEquals(List.of(1, 2), StreamUtils.interleave(Stream.empty(), Stream.of(1, 2)).toList());
        assertTrue(StreamUtils.interleave(Stream.empty(), Stream.empty()).toList().isEmpty());
    }

    @Test
    void cyclesAShallowSnapshotAndStopsForAnEmptySource() {
        var element = new StringBuilder("a");
        var source = new ArrayList<>(Arrays.asList(element, null));
        var cycle = StreamUtils.cycle(source);
        source.clear();
        assertEquals(Arrays.asList(element, null, element, null, element), cycle.limit(5).toList());
        assertTrue(StreamUtils.cycle(List.of()).limit(1).toList().isEmpty());
    }

    @Test
    void treatsOnlyAnAbsentCollectionAsMissing() {
        assertTrue(StreamUtils.ofNullable(null).toList().isEmpty());
        assertTrue(StreamUtils.ofNullable(List.of()).toList().isEmpty());
        var values = Arrays.asList(null, "a", "a");
        assertEquals(values, StreamUtils.ofNullable(values).toList());
    }

    @Test
    void productStopsProbingTheRightInputOnceItsSizeOrEndIsReached() {
        for (boolean sized : new boolean[]{true, false}) {
            var right = new Spliterators.AbstractSpliterator<Integer>(1, sized ? Spliterator.SIZED : 0) {
                int calls;

                @Override
                public boolean tryAdvance(Consumer<? super Integer> action) {
                    if (++calls > 1) return false;
                    action.accept(5);
                    return true;
                }
            };
            try (var product = StreamUtils.cartesianProduct(Stream.of(1, 2, 3),
                StreamSupport.stream(right, false), Integer::sum)) {
                assertEquals(List.of(6, 7, 8), product.toList());
                assertEquals(sized ? 1 : 2, right.calls);
            }
        }
    }

    @Test
    void replaysTheRightSideInOrderWithoutReadingItTwice() {
        var seen = new ArrayList<Integer>();
        var product = StreamUtils.cartesianProduct(Stream.of("a", null), Stream.of(1, null).peek(seen::add));
        assertTrue(seen.isEmpty());
        assertEquals(List.of(Pair.of("a", 1), Pair.of("a", null), Pair.of(null, 1), Pair.of(null, null)),
            product.toList());
        assertEquals(Arrays.asList(1, null), seen);
    }

    @Test
    void computesOnlyTheRequestedPartOfTheCartesianProduct() {
        var firstRow = StreamUtils.cartesianProduct(guardedSequence(1), guardedSequence(3), (a, b) -> a * 10 + b);
        assertEquals(List.of(11, 12, 13), firstRow.limit(3).toList());
        var rows = StreamUtils.cartesianProduct(guardedSequence(3), Stream.of("a", "b"), (a, b) -> a + b);
        assertEquals(List.of("1a", "1b", "2a", "2b", "3a"), rows.limit(5).toList());
    }

    @Test
    void shortCircuitsTheProductWhenEitherSideIsEmpty() {
        assertTrue(StreamUtils.cartesianProduct(Stream.empty(), guardedSequence(0)).toList().isEmpty());
        assertTrue(StreamUtils.cartesianProduct(guardedSequence(0), Stream.empty()).toList().isEmpty());
        var unknown = Stream.of(1).filter(n -> false);
        assertTrue(StreamUtils.cartesianProduct(guardedSequence(1), unknown).toList().isEmpty());
    }

    @Test
    void closesAllFiveInputsAfterAShortCircuit() {
        var closed = new ArrayList<Integer>();
        try (var zipped = StreamUtils.zip(
            Stream.of(1).onClose(() -> closed.add(1)), Stream.of(2).onClose(() -> closed.add(2)),
            Stream.of(3).onClose(() -> closed.add(3)), Stream.of(4).onClose(() -> closed.add(4)),
            Stream.of(5).onClose(() -> closed.add(5)), (a, b, c, d, e) -> a + b + c + d + e)) {
            assertEquals(15, zipped.findFirst().orElseThrow());
        }
        assertEquals(List.of(1, 2, 3, 4, 5), closed);
    }

    @Test
    void closesBothInputsEvenIfTheFirstCloseHandlerFails() {
        var first = new IllegalStateException("left");
        var second = new IllegalArgumentException("right");
        var stream = StreamUtils.interleave(
            Stream.of(1).onClose(() -> {
                throw first;
            }),
            Stream.of(2).onClose(() -> {
                throw second;
            }));
        assertSame(first, assertThrows(IllegalStateException.class, stream::close));
        assertArrayEquals(new Throwable[]{second}, first.getSuppressed());
        assertDoesNotThrow(stream::close);
    }

    @Test
    void closesSourcesIfAnotherInputHasAlreadyBeenConsumed() {
        var closed = new ArrayList<Integer>();
        var closeFailure = new IllegalArgumentException("close");
        var first = Stream.of(1).onClose(() -> closed.add(1));
        var consumed = Stream.of(2).onClose(() -> closed.add(2));
        var last = Stream.of(3).onClose(() -> {
            closed.add(3);
            throw closeFailure;
        });
        consumed.count();
        var failure = assertThrows(IllegalStateException.class,
            () -> StreamUtils.zip(first, consumed, last, (a, b, c) -> a + b + c));
        assertEquals(List.of(1, 2, 3), closed);
        assertArrayEquals(new Throwable[]{closeFailure}, failure.getSuppressed());
    }

    @Test
    void closesBothInputsWhenTheProductMapperFails() {
        var failure = new IllegalStateException("mapper");
        var closed = new ArrayList<String>();
        var product = StreamUtils.cartesianProduct(Stream.of(1).onClose(() -> closed.add("left")),
            Stream.of(2).onClose(() -> closed.add("right")), (a, b) -> {
                throw failure;
            });
        assertSame(failure, assertThrows(IllegalStateException.class, () -> {
            try (product) {
                product.toList();
            }
        }));
        assertEquals(List.of("left", "right"), closed);
    }

    @Test
    void rejectsNullSourcesAndMappersAtConstruction() {
        assertThrows(NullPointerException.class, () -> StreamUtils.zip(null, Stream.empty()));
        assertThrows(NullPointerException.class, () -> StreamUtils.zip(Stream.empty(), null));
        assertThrows(NullPointerException.class, () -> StreamUtils.zip(Stream.empty(), Stream.empty(), null));
        assertThrows(NullPointerException.class, () -> StreamUtils.zip(
            Stream.empty(), Stream.empty(), null, (a, b, c) -> a));
        assertThrows(NullPointerException.class, () -> StreamUtils.zip(
            Stream.empty(), Stream.empty(), Stream.empty(), Stream.empty(), null));
        assertThrows(NullPointerException.class, () -> StreamUtils.zip(
            Stream.empty(), Stream.empty(), Stream.empty(), Stream.empty(), Stream.empty(), null));
        assertThrows(NullPointerException.class, () -> StreamUtils.interleave(null, Stream.empty()));
        assertThrows(NullPointerException.class, () -> StreamUtils.interleave(Stream.empty(), null));
        assertThrows(NullPointerException.class, () -> StreamUtils.cycle(null));
        assertThrows(NullPointerException.class, () -> StreamUtils.cartesianProduct(null, Stream.empty()));
        assertThrows(NullPointerException.class, () -> StreamUtils.cartesianProduct(Stream.empty(), null));
        assertThrows(NullPointerException.class, () -> StreamUtils.cartesianProduct(Stream.empty(), Stream.empty(), null));
    }

    private static Stream<Integer> guardedSequence(int maxReads) {
        return Stream.iterate(1, value -> value + 1).peek(value -> {
            if (value > maxReads) fail("Read past the requested prefix of " + maxReads + " elements");
        });
    }
}

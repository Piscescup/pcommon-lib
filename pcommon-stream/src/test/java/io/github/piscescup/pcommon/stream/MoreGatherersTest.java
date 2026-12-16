package io.github.piscescup.pcommon.stream;

import io.github.piscescup.pcommon.lang.pair.Pair;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Gatherer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MoreGatherersTest {
    @Test
    void bufferedGatherersDoNotFlushWhenDownstreamIsAlreadyRejecting() {
        assertNoFlush(MoreGatherers.chunkBy(Function.identity()), 1);
        assertNoFlush(MoreGatherers.collapse(Objects::equals, Integer::sum), 1);
    }

    private static <T, A, R> void assertNoFlush(Gatherer<T, A, R> gatherer, T value) {
        var state = gatherer.initializer().get();
        assertTrue(gatherer.integrator().integrate(state, value, result -> fail("unexpected early output")));
        gatherer.finisher().accept(state, new Gatherer.Downstream<R>() {
            @Override
            public boolean isRejecting() {
                return true;
            }

            @Override
            public boolean push(R result) {
                return fail("unexpected output after rejection");
            }
        });
    }

    @Test
    void distinguishesGlobalKeysFromConsecutiveKeys() {
        List<String> words = Arrays.asList(null, null, "red", "sky", "a", "red", null);
        Function<String, Integer> length = word -> word == null ? null : word.length();
        var byLength = MoreGatherers.distinctBy(length);
        var byRun = MoreGatherers.distinctUntilChanged(length);

        assertEquals(Arrays.asList(null, "red", "a"), words.stream().gather(byLength).toList());
        assertEquals(Arrays.asList(null, "red", "a", "red", null), words.stream().gather(byRun).toList());
        assertEquals(Arrays.asList(null, "red", "sky", "a", "red", null),
                words.stream().gather(MoreGatherers.distinctUntilChanged()).toList());
        assertEquals(Arrays.asList("sky", null), Stream.of("sky", null).gather(byLength).toList());
        assertEquals(Arrays.asList(null, "sky"), Stream.of(null, "sky").gather(byRun).toList());
    }

    @Test
    void pairsAdjacentValuesInOrderAndAllowsNullResults() {
        var pairs = MoreGatherers.<String>pairwise();
        assertTrue(Stream.<String>empty().gather(pairs).toList().isEmpty());
        assertTrue(Stream.of("a").gather(pairs).toList().isEmpty());
        assertEquals(List.of(Pair.of("a", null), Pair.of(null, "b")),
                Stream.of("a", null, "b").gather(pairs).toList());
        assertEquals(List.of(3, 4),
                Stream.of(2, 5, 9).gather(MoreGatherers.pairwise((a, b) -> b - a)).toList());
        assertEquals(Arrays.asList(null, "b"),
                Stream.of("a", null, "b").gather(MoreGatherers.pairwise((a, b) -> b)).toList());
    }

    @Test
    void countsAllInputsBeforeFilteringAndRestartsEachEvaluation() {
        var indexed = MoreGatherers.<String>withIndex();
        assertEquals(List.of(Pair.of(0L, null), Pair.of(1L, "a")),
                Stream.of(null, "a").gather(indexed).toList());
        assertEquals(List.of(Pair.of(0L, "b")), Stream.of("b").gather(indexed).toList());
        assertEquals(Arrays.asList("0:a", null, "2:b"),
                Stream.of("a", null, "b")
                        .gather(MoreGatherers.mapIndexed((i, s) -> s == null ? null : i + ":" + s))
                        .toList());
        assertEquals(Arrays.asList("a", null, "c"),
                Stream.of("a", "skip", null, "skip", "c")
                        .gather(MoreGatherers.filterIndexed((i, s) -> i % 2 == 0))
                        .toList());
    }

    @Test
    void groupsOnlyAdjacentEqualKeysAndFlushesTheFinalChunk() {
        var chunks = MoreGatherers.<String, Integer>chunkBy(word -> word == null ? null : word.length());
        assertEquals(List.of(), Stream.<String>empty().gather(chunks).toList());
        assertEquals(List.of(List.of("a")), Stream.of("a").gather(chunks).toList());
        var result = Stream.of("a", "b", null, null, "c", "dd", "ee").gather(chunks).toList();
        assertEquals(List.of(List.of("a", "b"), Arrays.asList(null, null), List.of("c"), List.of("dd", "ee")),
                result);
        assertThrows(UnsupportedOperationException.class, () -> result.getFirst().add("x"));
        assertThrows(UnsupportedOperationException.class, () -> result.getLast().clear());
    }

    @Test
    void makesShallowChunkSnapshotsAndFinishesWhenTheUpstreamStops() {
        var first = new StringBuilder("a");
        var last = new StringBuilder("b");
        var words = new ArrayList<>(List.of(first, last, new StringBuilder("c")));
        var chunks = words.stream()
                .gather(MoreGatherers.takeUntil(value -> value == last))
                .gather(MoreGatherers.chunkBy(StringBuilder::length))
                .toList();
        words.clear();
        assertEquals(1, chunks.size());
        assertEquals(2, chunks.getFirst().size());
        assertSame(first, chunks.getFirst().getFirst());
        assertSame(last, chunks.getFirst().getLast());
    }

    @Test
    void takesTheFirstMatchInclusivelyWithoutReadingPastIt() {
        var visited = new ArrayList<Integer>();
        var result = Stream.iterate(0, n -> n + 1)
                .peek(visited::add)
                .gather(MoreGatherers.takeUntil(n -> n == 2))
                .limit(5)
                .toList();
        assertEquals(List.of(0, 1, 2), result);
        assertEquals(result, visited);
        assertEquals(Arrays.asList((String) null),
                Stream.of(null, "b").gather(MoreGatherers.takeUntil(Objects::isNull)).toList());
        assertEquals(List.of(1, 2), Stream.of(1, 2).gather(MoreGatherers.takeUntil(n -> false)).toList());
    }

    @Test
    void insertsSeparatorsOnlyBetweenElements() {
        var separated = MoreGatherers.intersperse("-");
        assertEquals(List.of(), Stream.<String>empty().gather(separated).toList());
        assertEquals(List.of("a"), Stream.of("a").gather(separated).toList());
        assertEquals(Arrays.asList("a", "-", null, "-", "b"),
                Stream.of("a", null, "b").gather(separated).toList());
        assertEquals(Arrays.asList("a", null, "b"),
                Stream.of("a", "b").gather(MoreGatherers.intersperse(null)).toList());
    }

    @Test
    void collapsesUsingTheAccumulatedValueAndFlushesTheTail() {
        var runs = MoreGatherers.collapse((sum, next) -> sum + next <= 5, Integer::sum);
        assertTrue(Stream.<Integer>empty().gather(runs).toList().isEmpty());
        assertEquals(List.of(8), Stream.of(8).gather(runs).toList());
        assertEquals(List.of(5, 5, 1), Stream.of(2, 3, 1, 4, 1).gather(runs).toList());
        assertEquals(Arrays.asList(null, "c", null),
                Stream.of("a", "b", "c", null)
                        .gather(MoreGatherers.collapse((a, b) -> a != null && b != null, (a, b) -> null))
                        .toList());
    }

    @Test
    void preservesEncounterOrderAcrossParallelPartitions() {
        var numbers = IntStream.range(0, 4096).boxed().toList();
        assertEquals(numbers, numbers.parallelStream()
                .gather(MoreGatherers.filterIndexed((i, n) -> i.longValue() == n))
                .toList());
        assertEquals(numbers.subList(0, 17), numbers.parallelStream()
                .gather(MoreGatherers.distinctBy(n -> n % 17))
                .toList());
        assertEquals(numbers.subList(1, numbers.size()), numbers.parallelStream()
                .gather(MoreGatherers.pairwise((a, b) -> b == a + 1 ? b : -1))
                .toList());
        assertEquals(List.of(numbers.subList(0, 2000), numbers.subList(2000, 4000), numbers.subList(4000, 4096)),
                numbers.parallelStream().gather(MoreGatherers.chunkBy(n -> n / 2000)).toList());
    }

    @Test
    void stopsImmediatelyWhenTheDownstreamRejectsFurtherElements() {
        assertStops(MoreGatherers.distinctBy(Function.identity()), List.of(1), List.of(1));
        assertStops(MoreGatherers.distinctUntilChanged(), List.of(1), List.of(1));
        assertStops(MoreGatherers.pairwise(), List.of(1, 2), List.of(Pair.of(1, 2)));
        assertStops(MoreGatherers.withIndex(), List.of(1), List.of(Pair.of(0L, 1)));
        assertStops(MoreGatherers.filterIndexed((i, n) -> i > 0), List.of(1, 2), List.of(2));
        assertStops(MoreGatherers.takeUntil(n -> false), List.of(1), List.of(1));
        assertStops(MoreGatherers.intersperse(0), List.of(1, 2), List.of(1, 0));
        assertStops(MoreGatherers.chunkBy(Function.identity()), List.of(1, 1, 2), List.of(List.of(1, 1)));
        assertStops(MoreGatherers.collapse(Objects::equals, Integer::sum), List.of(1, 2), List.of(1));
    }

    private static <T, A, R> void assertStops(Gatherer<T, A, R> gatherer, List<T> input, List<R> expected) {
        A state = gatherer.initializer().get();
        List<R> output = new ArrayList<>();
        Gatherer.Downstream<R> downstream = value -> {
            output.add(value);
            return output.size() < expected.size();
        };
        var integrator = gatherer.integrator();
        for (int i = 0; i < input.size(); i++) {
            assertEquals(i < input.size() - 1, integrator.integrate(state, input.get(i), downstream));
        }
        gatherer.finisher().accept(state, downstream);
        assertEquals(expected, output);
    }

    @Test
    void rejectsMissingCallbacksAtConstruction() {
        assertThrows(NullPointerException.class, () -> MoreGatherers.distinctBy(null));
        assertThrows(NullPointerException.class, () -> MoreGatherers.distinctUntilChanged(null));
        assertThrows(NullPointerException.class, () -> MoreGatherers.pairwise(null));
        assertThrows(NullPointerException.class, () -> MoreGatherers.mapIndexed(null));
        assertThrows(NullPointerException.class, () -> MoreGatherers.filterIndexed(null));
        assertThrows(NullPointerException.class, () -> MoreGatherers.chunkBy(null));
        assertThrows(NullPointerException.class, () -> MoreGatherers.takeUntil(null));
        assertThrows(NullPointerException.class, () -> MoreGatherers.collapse(null, Integer::sum));
        assertThrows(NullPointerException.class, () -> MoreGatherers.collapse(Objects::equals, null));
    }
}

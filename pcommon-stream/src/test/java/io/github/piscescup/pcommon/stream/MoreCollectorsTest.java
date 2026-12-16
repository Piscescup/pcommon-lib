package io.github.piscescup.pcommon.stream;

import io.github.piscescup.pcommon.lang.pair.Pair;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collector;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MoreCollectorsTest {
    @Test
    void emptyPartitionsAreNeutralWhenCombiningPartialResults() {
        var only = MoreCollectors.<Integer>onlyElement();
        assertEquals(7, combine(only, List.of(), List.of(7)));
        assertEquals(7, combine(only, List.of(7), List.of()));
        assertThrows(NoSuchElementException.class, () -> combine(only, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> combine(only, List.of(7), List.of(7)));
        var bounds = MoreCollectors.<Integer>minMax();
        assertEquals(Pair.of(1, 4), combine(bounds, List.of(2, 1, 4), List.of()).orElseThrow());
        assertEquals(Pair.of(1, 4), combine(bounds, List.of(), List.of(2, 1, 4)).orElseThrow());
        assertTrue(combine(bounds, List.of(), List.of()).isEmpty());
    }

    // Specify the partition boundary so this contract is independent of common-pool parallelism.
    private static <T, A, R> R combine(Collector<T, A, R> collector, List<T> left, List<T> right) {
        var first = collector.supplier().get();
        var second = collector.supplier().get();
        left.forEach(value -> collector.accumulator().accept(first, value));
        right.forEach(value -> collector.accumulator().accept(second, value));
        return collector.finisher().apply(collector.combiner().apply(first, second));
    }

    @Test
    void ranksInBothDirectionsKeepingDuplicatesAndIndependentResults() {
        var source = new ArrayList<>(List.of(4, 2, 1, 4, 3, 1));
        var greatest = source.stream().collect(MoreCollectors.topK(3));
        var least = source.stream().collect(MoreCollectors.bottomK(3));
        source.clear();
        assertEquals(List.of(4, 4, 3), greatest);
        assertEquals(List.of(1, 1, 2), least);
        assertThrows(UnsupportedOperationException.class, greatest::clear);
        assertThrows(UnsupportedOperationException.class, () -> least.add(10));
    }

    @Test
    void handlesZeroEmptyAndVeryLargeLimitsWithoutAllocatingForMissingElements() {
        assertTrue(Stream.of(1, 2).collect(MoreCollectors.topK(0)).isEmpty());
        assertTrue(Stream.of(1, 2).parallel().collect(MoreCollectors.bottomK(0)).isEmpty());
        assertTrue(Stream.<Integer>empty().collect(MoreCollectors.topK(2)).isEmpty());
        assertEquals(List.of(2, 1), Stream.of(1, 2).collect(MoreCollectors.topK(Integer.MAX_VALUE)));
        assertEquals(List.of(1, 2), Stream.of(2, 1).parallel().collect(MoreCollectors.bottomK(Integer.MAX_VALUE)));
        assertThrows(IllegalArgumentException.class, () -> MoreCollectors.topK(-1));
        assertThrows(IllegalArgumentException.class, () -> MoreCollectors.bottomK(Integer.MIN_VALUE));
    }

    @Test
    void retainsTheEarliestTiesEvenAcrossParallelPartitions() {
        record Score(int id, int points) {}
        var scores = IntStream.range(0, 4096).mapToObj(i -> new Score(i, i * 13 % 17)).toList();
        var byPoints = Comparator.comparingInt(Score::points);
        var greatest = MoreCollectors.topK(257, byPoints);
        var least = MoreCollectors.bottomK(257, byPoints);
        var expectedGreatest = scores.stream().sorted(byPoints.reversed()).limit(257).toList();
        var expectedLeast = scores.stream().sorted(byPoints).limit(257).toList();
        assertEquals(expectedGreatest, scores.stream().collect(greatest));
        assertEquals(expectedGreatest, scores.parallelStream().collect(greatest));
        assertEquals(expectedLeast, scores.stream().collect(least));
        assertEquals(expectedLeast, scores.parallelStream().collect(least));
    }

    @Test
    void respectsNullAwareComparatorsAndRejectsNullsInNaturalOrder() {
        var source = Arrays.asList(1, null, 3, null);
        Comparator<Integer> order = Comparator.nullsFirst(Comparator.naturalOrder());
        assertEquals(Arrays.asList(null, null, 1), source.stream().collect(MoreCollectors.bottomK(3, order)));
        assertEquals(Arrays.asList(3, 1, null), source.parallelStream().collect(MoreCollectors.topK(3, order)));
        assertEquals(Pair.of(null, 3), source.parallelStream().collect(MoreCollectors.minMax(order)).orElseThrow());
        assertEquals(Pair.of(null, null),
            Stream.of((Integer) null).collect(MoreCollectors.minMax(order)).orElseThrow());
        assertThrows(NullPointerException.class, () -> Stream.of((Integer) null).collect(MoreCollectors.topK(1)));
        assertThrows(NullPointerException.class, () -> Stream.of((Integer) null).collect(MoreCollectors.bottomK(1)));
        assertThrows(NullPointerException.class, () -> Stream.of((Integer) null).collect(MoreCollectors.minMax()));
    }

    @Test
    void countsNullsAndRetainsKeyOrderWhenMerging() {
        var source = new ArrayList<>(Arrays.asList("z", null, "a", "z", null, "z"));
        var counts = source.stream().collect(MoreCollectors.frequencies());
        var parallel = source.parallelStream().collect(MoreCollectors.frequencies());
        source.clear();
        assertEquals(Arrays.asList("z", null, "a"), new ArrayList<>(counts.keySet()));
        assertEquals(List.of(3L, 2L, 1L), List.copyOf(counts.values()));
        assertEquals(List.copyOf(counts.entrySet()), List.copyOf(parallel.entrySet()));
        assertThrows(UnsupportedOperationException.class, counts::clear);
        assertTrue(Stream.empty().collect(MoreCollectors.frequencies()).isEmpty());
    }

    @Test
    void findsBothExtremaAndKeepsTheFirstTie() {
        assertTrue(Stream.<Integer>empty().collect(MoreCollectors.minMax()).isEmpty());
        assertEquals(Pair.of(5, 5), Stream.of(5).collect(MoreCollectors.minMax()).orElseThrow());
        assertEquals(Pair.of(-1, 9), Stream.of(2, -1, 9, 1).collect(MoreCollectors.minMax()).orElseThrow());
        var words = List.of("to", "a", "red", "b", "sky", "of");
        var bounds = MoreCollectors.minMax(Comparator.comparingInt(String::length));
        assertEquals(Pair.of("a", "red"), words.stream().collect(bounds).orElseThrow());
        assertEquals(words.stream().collect(bounds), words.parallelStream().collect(bounds));
    }

    @Test
    void requiresExactlyOneElementAndCountsNullAsAnElement() {
        assertEquals("a", Stream.of("a").collect(MoreCollectors.onlyElement()));
        assertNull(Stream.of((String) null).parallel().collect(MoreCollectors.onlyElement()));
        assertThrows(NoSuchElementException.class, () -> Stream.empty().collect(MoreCollectors.onlyElement()));
        assertThrows(IllegalArgumentException.class, () -> Stream.of("a", "a").collect(MoreCollectors.onlyElement()));
        assertThrows(IllegalArgumentException.class,
            () -> Stream.of(null, "a").parallel().collect(MoreCollectors.onlyElement()));
    }

    @Test
    void groupsInEncounterOrderAndFreezesBothMapAndLists() {
        var source = new ArrayList<>(Arrays.asList("z", null, "xx", "a", null, "a"));
        var groups = source.stream().collect(MoreCollectors.toListMultimap(
            word -> word == null ? null : word.length()
        ));
        source.clear();
        assertEquals(Arrays.asList(1, null, 2), new ArrayList<>(groups.keySet()));
        assertEquals(List.of("z", "a", "a"), groups.get(1));
        assertEquals(Arrays.asList(null, null), groups.get(null));
        assertEquals(List.of("xx"), groups.get(2));
        assertThrows(UnsupportedOperationException.class, groups::clear);
        assertThrows(UnsupportedOperationException.class, () -> groups.get(null).clear());
        assertThrows(UnsupportedOperationException.class, () -> groups.get(1).set(0, "b"));
        assertTrue(Stream.<String>empty().collect(MoreCollectors.toListMultimap(String::length)).isEmpty());
    }

    @Test
    void mergesMappedListsInOrderWithNullKeysAndValues() {
        var source = Arrays.asList("aa", null, "z", "", "xy", "a", "ab", null);
        var collector = MoreCollectors.<String, Integer, Character>toListMultimap(
            word -> word == null || word.isEmpty() ? null : word.length(),
            word -> word == null ? null : word.isEmpty() ? '-' : word.charAt(0)
        );
        Map<Integer, List<Character>> groups = source.stream().collect(collector);
        var parallel = source.parallelStream().collect(collector);
        assertEquals(Arrays.asList(2, null, 1), new ArrayList<>(groups.keySet()));
        assertEquals(List.of('a', 'x', 'a'), groups.get(2));
        assertEquals(Arrays.asList(null, '-', null), groups.get(null));
        assertEquals(List.of('z', 'a'), groups.get(1));
        assertEquals(List.copyOf(groups.entrySet()), List.copyOf(parallel.entrySet()));
        assertThrows(UnsupportedOperationException.class, () -> parallel.get(2).add('b'));
    }

    @Test
    void rejectsNullCallbacksAtCollectorCreation() {
        assertThrows(NullPointerException.class, () -> MoreCollectors.topK(0, null));
        assertThrows(NullPointerException.class, () -> MoreCollectors.bottomK(1, null));
        assertThrows(NullPointerException.class, () -> MoreCollectors.minMax(null));
        assertThrows(NullPointerException.class, () -> MoreCollectors.toListMultimap(null));
        assertThrows(NullPointerException.class, () -> MoreCollectors.toListMultimap(String::length, null));
    }
}

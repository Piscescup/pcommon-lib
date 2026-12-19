package io.github.piscescup.pcommon.collect;

import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ListSelectionsTest {
    @Test
    void partitionsOncePreservingNullsOrderAndDuplicates() {
        var source = new ArrayList<>(Arrays.asList("odd", null, "ok", "odd", "b"));
        var reads = new AtomicInteger();
        Iterable<String> once = () -> {
            assertEquals(0, reads.getAndIncrement());
            return source.iterator();
        };
        var calls = new AtomicInteger();
        var groups = ListUtils.partitionBy(once, element -> {
            calls.incrementAndGet();
            return element != null && element.length() == 3;
        });
        assertEquals(5, calls.get());
        source.clear();
        assertEquals(List.of("odd", "odd"), groups.getLeft());
        assertEquals(Arrays.asList(null, "ok", "b"), groups.getRight());
        assertThrows(UnsupportedOperationException.class, groups.getLeft()::clear);
        assertThrows(UnsupportedOperationException.class, groups.getRight()::clear);
        assertThrows(NullPointerException.class, () -> ListUtils.partitionBy(null, _ -> true));
        assertThrows(NullPointerException.class, () -> ListUtils.partitionBy(source, null));
    }

    @Test
    void combinationsMatchRecursiveReferenceInLexicographicOrder() {
        for (int n = 0; n <= 10; n++) {
            var input = IntStream.range(0, n).boxed().toList();
            for (int k = 0; k <= n; k++) {
                List<List<Integer>> expected = new ArrayList<>();
                enumerate(input, 0, k, new ArrayList<>(), expected);
                assertEquals(expected, ListUtils.combinations(input, k));
            }
        }
        var list = new ArrayList<>(Arrays.asList("a", null, "a"));
        var choices = ListUtils.combinations(list, 2);
        list.clear();
        assertEquals(List.of(Arrays.asList("a", null), List.of("a", "a"), Arrays.asList(null, "a")), choices);
        assertThrows(UnsupportedOperationException.class, choices::clear);
        assertThrows(UnsupportedOperationException.class, choices.getFirst()::clear);
        assertThrows(IndexOutOfBoundsException.class, () -> choices.get(3));
        assertThrows(IllegalArgumentException.class, () -> ListUtils.combinations(list, -1));
        assertThrows(IllegalArgumentException.class, () -> ListUtils.combinations(list, 1));
    }

    private static void enumerate(List<Integer> source, int start, int slots, List<Integer> chosen,
                                  List<List<Integer>> result) {
        if (slots == 0) {
            result.add(List.copyOf(chosen));
            return;
        }
        for (int i = start; i < source.size(); i++) {
            chosen.add(source.get(i));
            enumerate(source, i + 1, slots - 1, chosen, result);
            chosen.removeLast();
        }
    }

    @Test
    void accessesLargeValidViewsAtBothEndsWithoutEnumeratingThem() {
        var numbers = IntStream.range(0, 33).boxed().toList();
        var large = ListUtils.combinations(numbers, 16);
        assertEquals(1_166_803_110, large.size());
        assertEquals(numbers.subList(0, 16), large.getFirst());
        assertEquals(numbers.subList(17, 33), large.getLast());
        assertThrows(IllegalArgumentException.class, () -> ListUtils.combinations(Collections.nCopies(34, 0), 17));
        assertThrows(IllegalArgumentException.class,
            () -> ListUtils.combinations(Collections.nCopies(Integer.MAX_VALUE, 0), 2));
        assertEquals(List.of(List.of()), ListUtils.combinations(Collections.nCopies(Integer.MAX_VALUE, null), 0));
        var twelve = numbers.subList(0, 12);
        var orderings = ListUtils.permutations(twelve);
        assertEquals(479_001_600, orderings.size());
        assertEquals(twelve, orderings.getFirst());
        assertEquals(twelve.reversed(), orderings.getLast());
        assertThrows(IllegalArgumentException.class, () -> ListUtils.permutations(numbers));
    }

    @Test
    void permutationsUsePositionsAndProtectBothListLevels() {
        var list = new ArrayList<>(Arrays.asList("a", null, "a"));
        var orderings = ListUtils.permutations(list);
        list.clear();
        assertEquals(6, orderings.size());
        assertEquals(Arrays.asList("a", null, "a"), orderings.getFirst());
        assertEquals(3, new HashSet<>(orderings).size());
        assertEquals(List.of(List.of()), ListUtils.permutations(List.of()));
        assertEquals(List.of(List.of(1, 2, 3), List.of(1, 3, 2), List.of(2, 1, 3),
            List.of(2, 3, 1), List.of(3, 1, 2), List.of(3, 2, 1)), ListUtils.permutations(List.of(1, 2, 3)));
        assertThrows(UnsupportedOperationException.class, orderings::clear);
        assertThrows(UnsupportedOperationException.class, orderings.getLast()::clear);
        assertThrows(IndexOutOfBoundsException.class, () -> orderings.get(-1));
    }
}

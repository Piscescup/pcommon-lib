package io.github.piscescup.pcommon.collect;

import io.github.piscescup.pcommon.lang.pair.MutablePair;
import io.github.piscescup.pcommon.lang.pair.Pair;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ListUtilsTest {
    @Test
    void partitionsIntoIndependentUnmodifiableBatches() {
        var source = new LinkedList<>(Arrays.asList(1, null, 3, 4, 5));
        List<List<Number>> batches = ListUtils.partition(source, 2);
        assertEquals(Arrays.asList(1, null, 3, 4, 5), source);
        source.clear();
        assertEquals(List.of(Arrays.asList(1, null), List.of(3, 4), List.of(5)), batches);
        assertThrows(UnsupportedOperationException.class, batches::clear);
        assertThrows(UnsupportedOperationException.class, () -> batches.getFirst().set(0, 10));
        assertThrows(UnsupportedOperationException.class, () -> batches.getLast().add(6));
    }

    @Test
    void validatesBatchSizeAndHandlesEmptyExactAndOversizedBatches() {
        assertTrue(ListUtils.partition(List.of(), 1).isEmpty());
        assertEquals(List.of(List.of(1), List.of(2)), ListUtils.partition(List.of(1, 2), 1));
        assertEquals(List.of(List.of(1, 2)), ListUtils.partition(List.of(1, 2), Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> ListUtils.partition(List.of(), 0));
        assertThrows(IllegalArgumentException.class, () -> ListUtils.partition(List.of(1), -1));
    }

    @Test
    void zipsOnlyMatchingPositionsAndRetainsNullComponents() {
        var left = new LinkedList<>(Arrays.asList("a", null, "c"));
        var right = new LinkedList<>(Arrays.asList(null, 2));
        List<Pair<CharSequence, Number>> pairs = ListUtils.zip(left, right);
        left.clear();
        right.clear();
        assertEquals(List.of(Pair.of("a", null), Pair.of(null, 2)), pairs);
        assertThrows(UnsupportedOperationException.class, pairs::clear);
        assertTrue(ListUtils.zip(List.of(), List.of(1)).isEmpty());
        assertTrue(ListUtils.zip(List.of(1), List.of()).isEmpty());
    }

    @Test
    void mapsEachMatchingPositionOnceAndAllowsNullResults() {
        var calls = new ArrayList<Pair<String, Integer>>();
        var values = ListUtils.zip(Arrays.asList("x", null), Arrays.asList(null, 2, 3), (name, id) -> {
            calls.add(Pair.of(name, id));
            return name;
        });
        assertEquals(List.of(Pair.of("x", null), Pair.of(null, 2)), calls);
        assertEquals(Arrays.asList("x", null), values);
        assertThrows(UnsupportedOperationException.class, values::clear);
    }

    @Test
    void checksSizesBeforeInvokingTheStrictMapper() {
        assertThrows(IllegalArgumentException.class, () -> ListUtils.zipStrict(List.of(1), List.of(2, 3)));
        assertThrows(IllegalArgumentException.class, () -> ListUtils.zipStrict(
            List.of(1, 2), List.of(3), (left, right) -> fail("Mapper called for lists of different sizes")
        ));
        var error = assertThrows(NullPointerException.class,
            () -> ListUtils.zipStrict(List.of(1), List.of(), null));
        assertEquals("mapper", error.getMessage());
        assertTrue(ListUtils.zipStrict(List.of(), List.of()).isEmpty());
        assertEquals(List.of(Pair.of(1, "a")), ListUtils.zipStrict(List.of(1), List.of("a")));
        var sums = ListUtils.zipStrict(List.of(1, 2), List.of(3, 4), Integer::sum);
        assertEquals(List.of(4, 6), sums);
        assertThrows(UnsupportedOperationException.class, sums::clear);
    }

    @Test
    void padsOnlyMissingPositionsOnEitherSide() {
        var pairs = ListUtils.zipLongest(Arrays.asList(1, null), List.of("a", "b", "c"), 0, "-");
        assertEquals(List.of(Pair.of(1, "a"), Pair.of(null, "b"), Pair.of(0, "c")), pairs);
        assertThrows(UnsupportedOperationException.class, pairs::clear);
        assertEquals(List.of(Pair.of(1, "a"), Pair.of(2, "-")),
            ListUtils.zipLongest(List.of(1, 2), List.of("a"), 0, "-"));
        assertEquals(List.of(Pair.of(null, "a")), ListUtils.zipLongest(List.of(), List.of("a"), null, "-"));
        assertTrue(ListUtils.zipLongest(List.of(), List.of(), null, null).isEmpty());
    }

    @Test
    void unzipsSnapshotsOfBothComponents() {
        var first = MutablePair.of(1, "a");
        var pairs = new ArrayList<>(List.of(first, MutablePair.<Integer, String>of(null, null)));
        Pair<List<Number>, List<CharSequence>> columns = ListUtils.unzip(pairs);
        first.setLeft(2);
        first.setRight("b");
        pairs.clear();
        assertEquals(Arrays.asList(1, null), columns.getLeft());
        assertEquals(Arrays.asList("a", null), columns.getRight());
        assertThrows(UnsupportedOperationException.class, columns.getLeft()::clear);
        assertThrows(UnsupportedOperationException.class, columns.getRight()::clear);
        assertEquals(Pair.of(List.of(), List.of()), ListUtils.unzip(List.of()));
        assertThrows(NullPointerException.class, () -> ListUtils.unzip(Arrays.asList(Pair.of(1, 2), null)));
    }

    @Test
    void keepsTheFirstElementForEachKeyIncludingNull() {
        var words = new ArrayList<>(Arrays.asList("one", null, "to", "two", "", "of"));
        var calls = new ArrayList<String>();
        var distinct = ListUtils.distinctBy(words, word -> {
            calls.add(word);
            return word == null || word.isEmpty() ? null : word.length();
        });
        assertEquals(words, calls);
        words.clear();
        assertEquals(Arrays.asList("one", null, "to"), distinct);
        assertThrows(UnsupportedOperationException.class, distinct::clear);
    }

    @Test
    void rotatesInBothDirectionsWithoutChangingTheSource() {
        var source = new LinkedList<>(Arrays.asList(1, null, 3));
        var right = ListUtils.rotate(source, 4);
        var left = ListUtils.rotate(source, -1);
        var sameOrder = ListUtils.rotate(source, 0);
        assertEquals(right, ListUtils.rotate(source, Integer.MIN_VALUE));
        assertTrue(ListUtils.rotate(List.of(), 1).isEmpty());
        assertEquals(Arrays.asList(1, null, 3), source);
        source.clear();
        assertEquals(Arrays.asList(3, 1, null), right);
        assertEquals(Arrays.asList(null, 3, 1), left);
        assertEquals(Arrays.asList(1, null, 3), sameOrder);
        assertThrows(UnsupportedOperationException.class, right::clear);
    }

    @Test
    void slicesHalfOpenRangesAndSharesOnlyTheElements() {
        var value = new StringBuilder("a");
        var source = new LinkedList<>(Arrays.asList(new StringBuilder("b"), null, value));
        var slice = ListUtils.slice(source, 1, 3);
        assertTrue(ListUtils.slice(source, 3, 3).isEmpty());
        assertTrue(ListUtils.slice(List.of(), 0, 0).isEmpty());
        assertThrows(IndexOutOfBoundsException.class, () -> ListUtils.slice(source, -1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> ListUtils.slice(source, 2, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> ListUtils.slice(source, 1, 4));
        source.clear();
        assertEquals(Arrays.asList(null, value), slice);
        assertSame(value, slice.getLast());
        assertThrows(UnsupportedOperationException.class, slice::clear);
    }

    @Test
    void rejectsNullInputsAndCallbacksEvenForEmptyLists() {
        assertThrows(NullPointerException.class, () -> ListUtils.partition(null, 1));
        assertThrows(NullPointerException.class, () -> ListUtils.zip(null, List.of()));
        assertThrows(NullPointerException.class, () -> ListUtils.zip(List.of(), null));
        assertThrows(NullPointerException.class, () -> ListUtils.zip(List.of(), List.of(), null));
        assertThrows(NullPointerException.class, () -> ListUtils.zipStrict(null, List.of()));
        assertThrows(NullPointerException.class, () -> ListUtils.zipStrict(List.of(), List.of(), null));
        assertThrows(NullPointerException.class, () -> ListUtils.zipLongest(List.of(), null, 0, 0));
        assertThrows(NullPointerException.class, () -> ListUtils.unzip(null));
        assertThrows(NullPointerException.class, () -> ListUtils.distinctBy(null, x -> x));
        assertThrows(NullPointerException.class, () -> ListUtils.distinctBy(List.of(), null));
        assertThrows(NullPointerException.class, () -> ListUtils.rotate(null, 0));
        assertThrows(NullPointerException.class, () -> ListUtils.slice(null, 0, 0));
    }
}

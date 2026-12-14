package io.github.piscescup.pcommon.collect;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class MapUtilsTest {
    @Test
    void indexesNullableElementsInEncounterOrderAndTakesAShallowSnapshot() {
        var word = new StringBuilder("blue");
        var words = new ArrayList<>(Arrays.asList(word, null, new StringBuilder("red")));
        var index = MapUtils.indexBy(words, value -> value == null ? null : value.length());
        words.clear();

        assertEquals(Arrays.asList(4, null, 3), new ArrayList<>(index.keySet()));
        assertSame(word, index.get(4));
        assertNull(index.get(null));
        assertThrows(UnsupportedOperationException.class, () -> index.remove(4));
        assertThrows(UnsupportedOperationException.class, () -> index.entrySet().iterator().next().setValue(null));
    }

    @Test
    void rejectsDuplicateKeysEvenWhenTheFirstValueIsNull() {
        assertThrows(IllegalArgumentException.class,
                () -> MapUtils.indexBy(Arrays.asList(null, "word"), word -> null));
        assertThrows(IllegalArgumentException.class,
                () -> MapUtils.indexBy(List.of("red", "sky"), String::length));

        Map<String, Integer> source = new LinkedHashMap<>();
        source.put(null, null);
        source.put("a", null);
        assertThrows(IllegalArgumentException.class, () -> MapUtils.invert(source));
        assertThrows(IllegalArgumentException.class, () -> MapUtils.mapKeys(source, key -> null));
    }

    @Test
    void mergesInEncounterOrderWithoutMovingTheFirstKey() {
        var words = new ArrayList<>(List.of("red", "blue", "sky", "sea"));
        var result = MapUtils.indexBy(words, String::length, (left, right) -> left + "-" + right);
        words.clear();

        assertEquals(List.of(3, 4), new ArrayList<>(result.keySet()));
        assertEquals(Map.of(3, "red-sky-sea", 4, "blue"), result);
        assertThrows(UnsupportedOperationException.class, result::clear);
    }

    @Test
    void keepsNullMergeResultsAndPassesThemToSubsequentMerges() {
        var result = MapUtils.indexBy(List.of("red", "sky", "sea"), word -> null,
                (left, right) -> left == null ? "after-null-" + right : null);
        assertEquals("after-null-sea", result.get(null));

        var merged = MapUtils.indexBy(Arrays.asList(null, "red", null), word -> 1,
                (left, right) -> right == null ? null : "merged-" + right);
        assertTrue(merged.containsKey(1));
        assertNull(merged.get(1));
        var firstNull = MapUtils.indexBy(Arrays.asList(null, "red"), word -> 1,
                (left, right) -> left == null ? "merged-" + right : left);
        assertEquals("merged-red", firstNull.get(1));
    }

    @Test
    void invertsAndTransformsNullableEntriesWithoutChangingTheSource() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("blue", 4);
        source.put(null, 0);
        source.put("red", null);
        var inverse = MapUtils.invert(source);
        var byLength = MapUtils.mapKeys(source, key -> key == null ? null : key.length());
        var labels = MapUtils.mapValues(source, value -> value == null ? "none" : null);
        assertEquals(Arrays.asList("blue", null, "red"), new ArrayList<>(source.keySet()));
        source.clear();

        assertEquals(Arrays.asList(4, 0, null), new ArrayList<>(inverse.keySet()));
        assertEquals("red", inverse.get(null));
        assertNull(inverse.get(0));
        assertEquals(Arrays.asList(4, null, 3), new ArrayList<>(byLength.keySet()));
        assertEquals(0, byLength.get(null));
        assertNull(byLength.get(3));
        assertEquals(Arrays.asList("blue", null, "red"), new ArrayList<>(labels.keySet()));
        assertEquals(Arrays.asList(null, null, "none"), new ArrayList<>(labels.values()));
        assertThrows(UnsupportedOperationException.class, inverse::clear);
        assertThrows(UnsupportedOperationException.class, byLength::clear);
        assertThrows(UnsupportedOperationException.class, labels::clear);
    }

    @Test
    void filtersKeysAndValuesIndependentlyInSourceOrder() {
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("blue", 4);
        source.put(null, 0);
        source.put("red", null);
        var named = MapUtils.filterKeys(source, Objects::nonNull);
        var numbered = MapUtils.filterValues(source, Objects::nonNull);
        source.clear();

        assertEquals(List.of("blue", "red"), new ArrayList<>(named.keySet()));
        assertNull(named.get("red"));
        assertEquals(Arrays.asList("blue", null), new ArrayList<>(numbered.keySet()));
        assertEquals(0, numbered.get(null));
        assertThrows(UnsupportedOperationException.class, named::clear);
        assertThrows(UnsupportedOperationException.class, numbered::clear);
    }

    @Test
    void rejectsRetainedKeysThatCollideUnderStandardMapEquality() {
        var source = new IdentityHashMap<String, Integer>();
        source.put(new String("key"), 1);
        source.put(new String("key"), 2);
        assertThrows(IllegalArgumentException.class, () -> MapUtils.mapValues(source, Function.identity()));
        assertThrows(IllegalArgumentException.class, () -> MapUtils.filterKeys(source, key -> true));
        assertThrows(IllegalArgumentException.class, () -> MapUtils.filterValues(source, value -> true));
        assertEquals(Map.of("key", 2), MapUtils.filterValues(source, value -> value == 2));
    }

    @Test
    void acceptsEmptySourcesWithoutInvokingCallbacks() {
        assertTrue(MapUtils.indexBy(List.of(), value -> fail()).isEmpty());
        assertTrue(MapUtils.indexBy(List.of(), value -> fail(), (a, b) -> fail()).isEmpty());
        assertTrue(MapUtils.invert(Map.of()).isEmpty());
        assertTrue(MapUtils.mapKeys(Map.of(), value -> fail()).isEmpty());
        assertTrue(MapUtils.mapValues(Map.of(), value -> fail()).isEmpty());
        assertTrue(MapUtils.filterKeys(Map.of(), value -> fail()).isEmpty());
        assertTrue(MapUtils.filterValues(Map.of(), value -> fail()).isEmpty());
    }

    @Test
    void rejectsNullSourcesAndValidatesCallbacksEvenForEmptyInputs() {
        assertThrows(NullPointerException.class, () -> MapUtils.indexBy(null, Function.identity()));
        assertThrows(NullPointerException.class, () -> MapUtils.indexBy(List.of(), null));
        assertThrows(NullPointerException.class, () -> MapUtils.indexBy(null, Function.identity(), (a, b) -> a));
        assertThrows(NullPointerException.class, () -> MapUtils.indexBy(List.of(), null, (a, b) -> a));
        assertThrows(NullPointerException.class, () -> MapUtils.indexBy(List.of(), Function.identity(), null));
        assertThrows(NullPointerException.class, () -> MapUtils.invert(null));
        assertThrows(NullPointerException.class, () -> MapUtils.mapKeys(null, Function.identity()));
        assertThrows(NullPointerException.class, () -> MapUtils.mapKeys(Map.of(), null));
        assertThrows(NullPointerException.class, () -> MapUtils.mapValues(null, Function.identity()));
        assertThrows(NullPointerException.class, () -> MapUtils.mapValues(Map.of(), null));
        assertThrows(NullPointerException.class, () -> MapUtils.filterKeys(null, key -> true));
        assertThrows(NullPointerException.class, () -> MapUtils.filterKeys(Map.of(), null));
        assertThrows(NullPointerException.class, () -> MapUtils.filterValues(null, value -> true));
        assertThrows(NullPointerException.class, () -> MapUtils.filterValues(Map.of(), null));
    }
}

package io.github.piscescup.pcommon.collect;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CollectionUtilsTest {
    @Test
    void treatsNullAsEmptyAndPassesThroughExistingCollections() {
        var source = new ArrayList<String>();
        assertTrue(CollectionUtils.isEmpty(null));
        assertTrue(CollectionUtils.isEmpty(source));
        assertSame(source, CollectionUtils.emptyIfNull(source));
        source.add(null);
        assertFalse(CollectionUtils.isEmpty(source));
        assertSame(source, CollectionUtils.emptyIfNull(source));
        var empty = CollectionUtils.<String>emptyIfNull(null);
        assertTrue(empty.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> empty.add("value"));
    }

    @Test
    void stopsAtTheFirstMatchAndReportsMissingValues() {
        var inspected = new ArrayList<Integer>();
        var result = CollectionUtils.findFirst(Arrays.asList(null, 2, 4, 6), value -> {
            inspected.add(value);
            return value != null && value > 2;
        });
        assertEquals(4, result.orElseThrow());
        assertEquals(Arrays.asList(null, 2, 4), inspected);
        assertTrue(CollectionUtils.findFirst(List.of(1, 2), value -> value > 2).isEmpty());
        assertTrue(CollectionUtils.findFirst(List.of(), value -> fail()).isEmpty());
        assertThrows(NullPointerException.class,
                () -> CollectionUtils.findFirst(Arrays.asList(null, 1), Objects::isNull));
    }

    @Test
    void requiresExactlyOneElementAndAllowsASoleNull() {
        assertEquals("one", CollectionUtils.onlyElement(List.of("one")));
        assertNull(CollectionUtils.onlyElement(Collections.singleton(null)));
        assertThrows(NoSuchElementException.class, () -> CollectionUtils.onlyElement(List.of()));
        assertThrows(IllegalArgumentException.class, () -> CollectionUtils.onlyElement(List.of("x", "x")));
    }

    @Test
    void countsInFirstOccurrenceOrderUsingASingleIterator() {
        var source = new ArrayList<>(Arrays.asList("red", null, "blue", "red", null, "red"));
        Stream<String> stream = source.stream();
        var counts = CollectionUtils.frequencyMap(stream::iterator);
        source.clear();
        assertEquals(Arrays.asList("red", null, "blue"), new ArrayList<>(counts.keySet()));
        assertEquals(List.of(3L, 2L, 1L), new ArrayList<>(counts.values()));
        assertThrows(UnsupportedOperationException.class, counts::clear);
        assertTrue(CollectionUtils.frequencyMap(List.of()).isEmpty());
    }

    @Test
    void rejectsNullSearchAndCountingArguments() {
        assertThrows(NullPointerException.class, () -> CollectionUtils.findFirst(null, value -> true));
        assertThrows(NullPointerException.class, () -> CollectionUtils.findFirst(List.of(), null));
        assertThrows(NullPointerException.class, () -> CollectionUtils.onlyElement(null));
        assertThrows(NullPointerException.class, () -> CollectionUtils.frequencyMap(null));
    }
}

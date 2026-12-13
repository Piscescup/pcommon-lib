package io.github.piscescup.pcommon.lang.pair;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.*;

class PairTest {
    @Test
    void acceptsJdkCallbacks() {
        Pair<String, Integer> pair = Pair.of("k", 3);
        BiFunction<CharSequence, Number, String> format = (key, value) -> key + "=" + value;
        assertEquals("k=3", pair.apply(format));

        Map<String, Integer> result = new HashMap<>();
        BiConsumer<String, Integer> put = result::put;
        pair.accept(put);
        assertEquals(Map.of("k", 3), result);
    }

    @Test
    void comparesLeftThenRightWithNullsFirst() {
        Pair<String, Integer> pair = Pair.of("a", 2);
        assertTrue(pair.compareTo(Pair.of(null, 3)) > 0);
        assertTrue(pair.compareTo(Pair.of("a", null)) > 0);
        assertTrue(pair.compareTo(Pair.of("a", 3)) < 0);
        assertEquals(0, pair.compareTo(MutablePair.of("a", 2)));
        assertTrue(Pair.of(1, new Object()).compareTo(Pair.of(2, new Object())) < 0);
    }

    @ParameterizedTest
    @CsvSource({"a,b", "a,", ",b", ","})
    void comparesNullableElementsAcrossImplementations(String left, String right) {
        var immutable = ImmutablePair.of(left, right);
        var mutable = MutablePair.of(left, right);
        assertEquals(immutable, mutable);
        assertEquals(mutable, immutable);
        assertEquals(immutable.hashCode(), mutable.hashCode());
        assertNotEquals(immutable, Pair.of("other", right));
        assertNotEquals(immutable, Pair.of(left, "other"));

        var entries = new HashSet<Pair<String, String>>();
        entries.add(immutable);
        assertTrue(entries.contains(mutable));
    }

    @Test
    void mapEntryIsAnImmutableSnapshotEvenWithNulls() {
        var pair = MutablePair.<String, String>of(null, null);
        var entry = pair.toMapEntry();
        pair.setLeft("a");
        pair.setRight("b");
        assertNull(entry.getKey());
        assertNull(entry.getValue());
        assertThrows(UnsupportedOperationException.class, () -> entry.setValue("other"));
    }
}

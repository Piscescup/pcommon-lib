package io.github.piscescup.pcommon.lang.pair;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.AbstractMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.*;

class PairTest {
    @Test
    void mutableEntryFactoriesCopyValuesWithoutSharingLaterUpdates() {
        var entry = new AbstractMap.SimpleEntry<>("key", 1);
        var copied = MutablePair.of(entry);
        var checked = MutablePair.ofAllNonNull(entry);
        var immutable = ImmutablePair.ofAllNonNull("key", 1);
        assertEquals(immutable, MutablePair.ofAllNonNull("key", 1));
        assertEquals(copied, checked);
        assertEquals(checked, checked);
        assertNotEquals(checked, Map.entry("key", 1));
        entry.setValue(null);
        copied.setRight(2);
        assertEquals(immutable, checked);
        assertNotEquals(checked, copied);
        assertEquals(MutablePair.left("key"), MutablePair.of(entry));
        assertThrows(NullPointerException.class, () -> MutablePair.ofAllNonNull(entry));
        assertThrows(NullPointerException.class, () -> MutablePair.ofAllNonNull(new AbstractMap.SimpleEntry<>(null, 2)));
        assertThrows(NullPointerException.class, () -> MutablePair.ofAllNonNull(null, 2));
        assertThrows(NullPointerException.class, () -> MutablePair.ofAllNonNull("key", null));
        assertThrows(NullPointerException.class, () -> MutablePair.of(null));
    }

    @Test
    void checkedMutablePairStoresExactlyTheValuesItValidated() {
        var entry = new AbstractMap.SimpleEntry<>("key", 1) {
            int keyReads;

            @Override
            public String getKey() {
                keyReads++;
                return super.getKey();
            }

            @Override
            public Integer getValue() {
                return setValue(null);
            }
        };
        assertEquals(Pair.of("key", 1), MutablePair.ofAllNonNull(entry));
        assertEquals(1, entry.keyReads);
        assertThrows(NullPointerException.class, () -> MutablePair.ofAllNonNull(entry));
    }

    @Test
    void transformationsProduceIndependentSnapshots() {
        var pair = MutablePair.of("abc", 4);
        var left = pair.mappedLeft(String::length);
        var right = pair.mappedRight(Object::toString);
        var both = pair.mapped(String::length, value -> value * 2);
        assertEquals(3, pair.applyLeft(String::length));
        assertEquals("4", pair.applyRight(Object::toString));
        pair.setLeft("changed");
        pair.setRight(7);
        assertEquals(Pair.of(3, 4), left);
        assertEquals(Pair.of("abc", "4"), right);
        assertEquals(Pair.of(3, 8), both);
    }

    @Test
    void validatesBothCallbacksBeforeRunningTheFirst() {
        var pair = Pair.of("a", "b");
        var order = new StringBuilder();
        assertThrows(NullPointerException.class, () -> pair.peek(order::append, null));
        assertThrows(NullPointerException.class, () -> pair.mapped(order::append, null));
        assertTrue(order.isEmpty());
        assertSame(pair, pair.peek(order::append, order::append));
        assertEquals("ab", order.toString());
    }

    @Test
    void entryFactoriesSnapshotBothComponentsAndEnforceNullPolicy() {
        var entry = new AbstractMap.SimpleEntry<>("key", "value");
        var snapshot = Pair.of(entry);
        assertEquals(snapshot, ImmutablePair.ofAllNonNull(entry));
        entry.setValue(null);
        assertEquals("value", snapshot.getRight());
        assertEquals(ImmutablePair.left("key"), Pair.of(entry));
        assertEquals(Pair.of(null, "value"), ImmutablePair.right("value"));
        assertThrows(NullPointerException.class, () -> ImmutablePair.ofAllNonNull(entry));
        assertThrows(NullPointerException.class, () -> ImmutablePair.ofAllNonNull(null, "value"));
        assertThrows(NullPointerException.class, () -> ImmutablePair.ofAllNonNull("key", null));
    }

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

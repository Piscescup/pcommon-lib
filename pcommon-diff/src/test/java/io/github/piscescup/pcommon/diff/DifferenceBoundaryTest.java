package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.diff.change.Modification;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class DifferenceBoundaryTest {
    @Test
    void emptyResultsOfDifferentKindsRemainDistinctAsHashKeys() {
        var diff = MapDiff.between(Map.of(), Map.of());
        var fields = ObjectDiffer.<String>builder().field("length", String::length).build();
        var empty = List.of(diff, diff.created(), diff.modified(), diff.deleted(), diff.toPatch(),
            SetDiff.between(Set.of(), Set.of()), fields.diff("a", "b"),
            MapSnapshot.capture(Map.of()), CollectionSnapshot.capture(List.of(), item -> item));

        assertEquals(empty.size(), new LinkedHashSet<>(empty).size());
        for (var left : empty) {
            for (var right : empty) {
                assertEquals(left == right, left.equals(right), () -> left + " compared with " + right);
            }
        }
    }

    @Test
    void keepsCollidingKeysAndNullDistinctThroughFilteringAndReversal() {
        record Key(int id) {
            @Override
            public int hashCode() {
                return 0;
            }
        }
        var before = new LinkedHashMap<Key, Integer>();
        var after = new LinkedHashMap<Key, Integer>();
        for (int i = 0; i < 32; i++) before.put(new Key(i), null);
        for (int i = 47; i >= 16; i--) after.put(new Key(i), i);
        before.put(null, 42);
        after.put(null, null);

        var diff = MapSnapshot.capture(before).diff(MapSnapshot.capture(after));
        assertEquals(49, diff.size());
        var selected = diff.filterIdentifiers(key -> key == null || key.id() % 8 == 0);
        assertIterableEquals(List.of(new Key(40), new Key(32)), selected.created().identifiers());
        assertIterableEquals(List.of(new Key(0), new Key(8)), selected.deleted().identifiers());
        assertIterableEquals(Arrays.asList(new Key(24), new Key(16), null), selected.modified().identifiers());
        assertTrue(selected.modified().find(new Key(17)).isEmpty());
        var inverse = selected.reverse().modified();
        assertEquals(new Modification<>(null, null, 42), inverse.find(null).orElseThrow());
        assertEquals(new Modification<>(new Key(16), 16, null), inverse.find(new Key(16)).orElseThrow());
    }

    @Test
    void filtersAndReversesWithoutUsingItemEqualityOrHashing() {
        class Item {
            @Override
            public int hashCode() {
                return fail("Hashed an item");
            }

            @Override
            public boolean equals(Object other) {
                return fail("Compared items outside the predicate");
            }
        }
        var original = new Item();
        var updated = new Item();
        var diff = MapDiff.between(Map.of("k", original), Map.of("k", updated), (a, b) -> a == b);
        var reversed = diff.modified().filter(change -> change.after() == updated).reverse();
        assertSame(updated, reversed.beforeMap().get("k"));
        assertSame(original, reversed.afterMap().get("k"));
    }

    @Test
    void countsLongRunsFromOneShotInputsInFirstOccurrenceOrder() {
        var before = Stream.concat(Stream.<String>generate(() -> null).limit(65_536), Stream.of("x"));
        var after = Stream.concat(Stream.generate(() -> "x").limit(65_537), Stream.of((String) null));
        var counts = CollectionDiff.<String>byCount(before::iterator, after::iterator);
        assertEquals(2, counts.size());
        assertIterableEquals(List.of(new Modification<>("x", 1L, 65_537L),
            new Modification<>(null, 65_536L, 1L)), counts.modified());
    }

    @Test
    void indexesBothSourcesBeforeAComparisonCanChangeTheirContents() {
        var before = new ArrayList<>(List.of("a1", "b2", "c3"));
        var after = new ArrayList<>(List.of("b4", "d5", "a6"));
        var diff = CollectionDiff.byKey(before, after, s -> s.charAt(0), (old, current) -> {
            before.clear();
            after.clear();
            return old.equals(current);
        });
        assertIterableEquals(List.of(new Modification<>('b', "b2", "b4"), new Modification<>('a', "a1", "a6")),
            diff.modified());
        assertEquals(Map.of('d', "d5"), diff.created().asMap());
        assertEquals(Map.of('c', "c3"), diff.deleted().asMap());
    }

    @Test
    void stopsAtTheFirstDuplicateBeforeCopyingOrRequestingAnotherItem() {
        var copies = new ArrayList<String>();
        var source = Stream.of("one", "two", "never").peek(s -> assertNotEquals("never", s));
        assertThrows(IllegalArgumentException.class,
            () -> CollectionSnapshot.<Integer, String, String>capture(source::iterator, String::length, value -> {
                copies.add(value);
                return null;
            }));
        assertEquals(List.of("one"), copies);
    }

    @Test
    void usesElementEqualityWhenASetComparatorIgnoresCaseAndRejectsNull() {
        var before = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        before.addAll(List.of("A", "keep"));
        var after = new LinkedHashSet<>(Arrays.asList("a", null, "keep"));
        var diff = SetDiff.between(before, after);
        assertIterableEquals(Arrays.asList("a", null), diff.created());
        assertIterableEquals(List.of("A"), diff.deleted());
        assertEquals(SetDiff.between(after, before), diff.reverse());
        assertIterableEquals(List.of("a"), diff.filter("a"::equals).created());
    }

    @Test
    void honorsBoxedAndPrimitiveFloatingPointRulesForTheSameFields() {
        record Reading(double zero, double missing) {
        }
        var differ = ObjectDiffer.<Reading>builder()
            .field("boxedZero", Reading::zero)
            .field("primitiveZero", Reading::zero, (a, b) -> a.doubleValue() == b.doubleValue())
            .field("boxedNaN", Reading::missing)
            .field("primitiveNaN", Reading::missing, (a, b) -> a.doubleValue() == b.doubleValue())
            .build();
        var diff = differ.diff(new Reading(-0.0, Double.NaN), new Reading(0.0, Double.NaN));
        assertEquals(List.of(new FieldChange<>("boxedZero", -0.0, 0.0),
            new FieldChange<>("primitiveNaN", Double.NaN, Double.NaN)), diff.modified());
        assertIterableEquals(List.of("primitiveZero", "boxedNaN"), diff.unchangedFields());
    }
}

package io.github.piscescup.pcommon.collect;

import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class SetUtilsTest {
    @Test
    void preservesEncounterOrderAndSnapshotsBothInputs() {
        var left = new LinkedHashSet<>(Arrays.asList(4, null, 2, 3));
        var right = new LinkedHashSet<>(Arrays.asList(3, 1, null, 5));
        var union = SetUtils.union(left, right);
        var common = SetUtils.intersection(left, right);
        var difference = SetUtils.difference(left, right);
        var symmetric = SetUtils.symmetricDifference(left, right);
        assertEquals(Arrays.asList(4, null, 2, 3), new ArrayList<>(left));
        assertEquals(Arrays.asList(3, 1, null, 5), new ArrayList<>(right));
        left.clear();
        right.clear();

        assertEquals(Arrays.asList(4, null, 2, 3, 1, 5), new ArrayList<>(union));
        assertEquals(Arrays.asList(null, 3), new ArrayList<>(common));
        assertEquals(List.of(4, 2), new ArrayList<>(difference));
        assertEquals(List.of(4, 2, 1, 5), new ArrayList<>(symmetric));
        for (var result : List.of(union, common, difference, symmetric)) {
            assertThrows(UnsupportedOperationException.class, result::clear);
        }
    }

    @Test
    void handlesEmptyIdenticalAndDisjointSets() {
        var values = Set.of(1, 2);
        assertEquals(values, SetUtils.union(Set.of(), values));
        assertTrue(SetUtils.intersection(Set.of(), values).isEmpty());
        assertEquals(values, SetUtils.intersection(values, values));
        assertTrue(SetUtils.difference(values, values).isEmpty());
        assertTrue(SetUtils.symmetricDifference(values, values).isEmpty());
        assertEquals(values, SetUtils.symmetricDifference(values, Set.of()));
        assertEquals(Set.of(1, 2, 3), SetUtils.symmetricDifference(values, Set.of(3)));
        var withNull = Collections.singleton(null);
        assertEquals(withNull, SetUtils.difference(withNull, values));
        assertTrue(SetUtils.intersection(withNull, values).isEmpty());
    }

    @Test
    void appliesElementEqualityEvenToIdentitySets() {
        Set<String> byIdentity = Collections.newSetFromMap(new IdentityHashMap<>());
        byIdentity.add(new String("a"));
        byIdentity.add(new String("a"));
        assertEquals(Set.of("a"), SetUtils.symmetricDifference(Set.of(), byIdentity));
        assertTrue(SetUtils.symmetricDifference(Set.of("a"), byIdentity).isEmpty());
        assertEquals(Set.of("a"), SetUtils.intersection(Set.of("a"), byIdentity));
        assertEquals(Set.of(Set.of(), Set.of("a")), SetUtils.powerSet(byIdentity));
    }

    @Test
    void powerSetRejectsIdentitySubsetsWithEqualElementsEvenWhenTheirSizeFits() {
        Set<String> candidate = Collections.newSetFromMap(new IdentityHashMap<>());
        candidate.add(new String("a"));
        assertTrue(SetUtils.powerSet(Set.of("a")).contains(candidate));
        candidate.add(new String("a"));
        assertEquals(2, candidate.size());
        var candidates = Set.of(candidate);
        for (var elements : List.of(Set.of("a"), Set.of("a", "b"))) {
            var subsets = SetUtils.powerSet(elements);
            assertFalse(subsets.contains(candidate));
            assertTrue(SetUtils.intersection(candidates, subsets).isEmpty());
            assertEquals(candidates, SetUtils.difference(candidates, subsets));
        }
    }

    @Test
    void enumeratesUnmodifiableSubsetsOfASnapshotInOrder() {
        var source = new LinkedHashSet<>(Arrays.asList(2, null, 1));
        var subsets = SetUtils.powerSet(source);
        source.clear();
        var both = new LinkedHashSet<>(Arrays.asList(2, null));
        var expected = List.of(Set.of(), Set.of(2), Collections.singleton(null), both,
            Set.of(1), Set.of(2, 1), new LinkedHashSet<>(Arrays.asList(null, 1)),
            new LinkedHashSet<>(Arrays.asList(2, null, 1)));
        assertTrue(subsets.spliterator().hasCharacteristics(Spliterator.ORDERED | Spliterator.DISTINCT));
        assertEquals(expected, subsets.stream().toList());
        assertEquals(Set.copyOf(expected).hashCode(), subsets.hashCode());
        assertEquals(Arrays.asList(2, null, 1), new ArrayList<>(subsets.stream().toList().getLast()));
        assertTrue(subsets.contains(both));
        assertFalse(subsets.contains(Set.of(3)));
        assertFalse(subsets.contains(null));
        assertThrows(UnsupportedOperationException.class, subsets::clear);
        assertThrows(UnsupportedOperationException.class, () -> subsets.iterator().next().add(3));
    }

    @Test
    void emptySetHasOneSubset() {
        var subsets = SetUtils.powerSet(Set.of());
        assertEquals(Set.of(Set.of()), subsets);
        assertEquals(0, subsets.hashCode());
    }

    @Test
    void computesLargePowerSetSizeAndMembershipWithoutEnumeratingAllSubsets() {
        var elements = new LinkedHashSet<>(IntStream.range(0, 30).boxed().toList());
        var subsets = SetUtils.powerSet(elements);
        assertEquals(1 << 30, subsets.size());
        assertTrue(subsets.contains(Set.of(2, 29)));
        assertFalse(subsets.contains(Set.of(30)));
        assertEquals(List.of(Set.of(), Set.of(0), Set.of(1)), subsets.stream().limit(3).toList());
        var firstFew = Set.of(Set.of(0), Set.of(1));
        assertEquals(firstFew, SetUtils.intersection(firstFew, subsets));
        assertTrue(SetUtils.difference(firstFew, subsets).isEmpty());
        elements.add(30);
        assertThrows(IllegalArgumentException.class, () -> SetUtils.powerSet(elements));
    }

    @Test
    void comparesPowerSetSnapshotsWithoutEnumeratingSubsets() {
        class Key {
            int hashes;

            @Override
            public int hashCode() {
                if (++hashes > 100) fail("Power set comparison enumerated subsets");
                return System.identityHashCode(this);
            }
        }
        var keys = IntStream.range(0, 30).mapToObj(_ -> new Key()).toList();
        var all = SetUtils.powerSet(new LinkedHashSet<>(keys));
        var reversed = SetUtils.powerSet(new LinkedHashSet<>(keys.reversed()));
        var fewer = SetUtils.powerSet(new LinkedHashSet<>(keys.subList(1, keys.size())));
        assertEquals(all, reversed);
        assertTrue(all.containsAll(reversed));
        assertTrue(all.containsAll(fewer));
        assertFalse(fewer.containsAll(all));
        assertNotEquals(fewer, all);
        assertTrue(all.containsAll(SetUtils.powerSet(Set.of())));
        assertTrue(all.containsAll(List.of(Set.of(keys.getFirst()))));
        assertFalse(all.containsAll(List.of(Set.of(new Key()))));

        var small = SetUtils.powerSet(Set.of(1, 2));
        var ordinary = Set.of(Set.<Integer>of(), Set.of(1), Set.of(2), Set.of(1, 2));
        assertEquals(small, ordinary);
        assertEquals(ordinary, small);
        assertNotEquals(small, SetUtils.powerSet(Set.of(2, 3)));
    }

    @Test
    void filtersAgainstLargePowerSetsWithoutGeneratingUnrelatedSubsets() {
        class FirstElement {
            boolean frozen;

            @Override
            public int hashCode() {
                if (frozen) fail("An unrelated subset was materialized");
                return 0;
            }
        }
        var first = new FirstElement();
        var elements = new LinkedHashSet<Object>();
        elements.add(first);
        IntStream.range(1, 30).forEach(elements::add);
        var subsets = SetUtils.powerSet(elements);
        first.frozen = true;

        var candidates = new LinkedHashSet<>(Arrays.asList(Set.of(29), Set.of(30), null, Set.of(2, 29)));
        assertEquals(List.of(Set.of(29), Set.of(2, 29)), new ArrayList<>(SetUtils.intersection(candidates, subsets)));
        assertEquals(Arrays.asList(Set.of(30), null), new ArrayList<>(SetUtils.difference(candidates, subsets)));
    }

    @Test
    void powerSetRejectsEvenNoOpMutations() {
        var subsets = SetUtils.powerSet(Set.of(1));
        assertThrows(UnsupportedOperationException.class, () -> subsets.add(Set.of(1)));
        assertThrows(UnsupportedOperationException.class, () -> subsets.addAll(Set.of()));
        assertThrows(UnsupportedOperationException.class, () -> subsets.remove(Set.of(2)));
        assertThrows(UnsupportedOperationException.class, () -> subsets.removeAll(Set.of()));
        assertThrows(UnsupportedOperationException.class, () -> subsets.retainAll(subsets));
        assertThrows(UnsupportedOperationException.class, () -> subsets.removeIf(set -> false));
        var iterator = subsets.iterator();
        iterator.next();
        assertThrows(UnsupportedOperationException.class, iterator::remove);
    }

    @Test
    void rejectsMissingInputsEvenWhenTheOtherSetIsEmpty() {
        assertThrows(NullPointerException.class, () -> SetUtils.union(null, Set.of()));
        assertThrows(NullPointerException.class, () -> SetUtils.union(Set.of(), null));
        assertThrows(NullPointerException.class, () -> SetUtils.intersection(null, Set.of()));
        assertThrows(NullPointerException.class, () -> SetUtils.intersection(Set.of(), null));
        assertThrows(NullPointerException.class, () -> SetUtils.difference(null, Set.of()));
        assertThrows(NullPointerException.class, () -> SetUtils.difference(Set.of(), null));
        assertThrows(NullPointerException.class, () -> SetUtils.symmetricDifference(null, Set.of()));
        assertThrows(NullPointerException.class, () -> SetUtils.symmetricDifference(Set.of(), null));
        assertThrows(NullPointerException.class, () -> SetUtils.powerSet(null));
    }
}

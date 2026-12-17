package io.github.piscescup.pcommon.diff.patch;

import io.github.piscescup.pcommon.contract.diff.Difference;
import io.github.piscescup.pcommon.diff.DetailedDifference;
import io.github.piscescup.pcommon.diff.MapDiff;
import io.github.piscescup.pcommon.diff.change.Change;
import io.github.piscescup.pcommon.diff.change.Creation;
import io.github.piscescup.pcommon.diff.group.Creations;
import io.github.piscescup.pcommon.diff.group.Deletions;
import io.github.piscescup.pcommon.diff.group.Modifications;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class MapPatchInputTest {
    @Test
    void capturesExternalChangesOnceForCheckingApplyingAndReversing() {
        var before = Map.of("drop", 1, "edit", 2);
        var diff = MapDiff.between(before, Map.of("edit", 3));
        var additions = new MutableCreations();
        additions.add(new Creation<>(null, 4));
        var patch = MapPatch.from(new ExternalDifference(additions, diff.modified(), diff.deleted()));
        additions.clear();

        var after = new LinkedHashMap<String, Integer>();
        after.put("edit", 3);
        after.put(null, 4);
        var indexed = MapDiff.between(before, after).toPatch();
        assertEquals(indexed, patch);
        assertEquals(patch, indexed);
        assertEquals(indexed.hashCode(), patch.hashCode());
        assertTrue(patch.canApplyTo(before));
        assertEquals(3, patch.conflicts(after).size());
        assertEquals(after, patch.applyTo(before));
        assertEquals(before, patch.reverse().applyTo(after));
    }

    @Test
    void rejectsMissingGroupsNullChangesAndDuplicateIdentifiersAtConstruction() {
        var before = new LinkedHashMap<String, Integer>();
        before.put(null, 1);
        before.put("edit", 2);
        var diff = MapDiff.between(before, Map.of("edit", 3));
        var additions = new MutableCreations();
        var input = new ExternalDifference(additions, diff.modified(), diff.deleted());
        assertThrows(NullPointerException.class,
            () -> MapPatch.from(new ExternalDifference(null, diff.modified(), diff.deleted())));
        additions.add(null);
        assertThrows(NullPointerException.class, () -> MapPatch.from(input));
        additions.set(0, new Creation<>("edit", 4));
        assertThrows(IllegalArgumentException.class, () -> MapPatch.from(input));
        additions.set(0, new Creation<>(null, 4));
        assertThrows(IllegalArgumentException.class, () -> MapPatch.from(input));
        additions.set(0, new Creation<>("new", 4));
        additions.add(new Creation<>(new String("new"), 5));
        assertThrows(IllegalArgumentException.class, () -> MapPatch.from(input));
    }

    private record ExternalDifference(Creations<String, Integer> created, Modifications<String, Integer> modified,
                                      Deletions<String, Integer> deleted) implements DetailedDifference<String, Integer> {
        @Override
        public Difference<String> identifiers() {
            return fail();
        }

        @Override
        public ExternalDifference reverse() {
            return fail();
        }

        @Override
        public ExternalDifference filter(Predicate<? super Change<String, Integer>> test) {
            return fail();
        }

        @Override
        public ExternalDifference filterIdentifiers(Predicate<? super String> test) {
            return fail();
        }
    }

    @SuppressWarnings("serial")
    private static final class MutableCreations extends ArrayList<Creation<String, Integer>>
        implements Creations<String, Integer> {
        @Override
        public Set<String> identifiers() {
            return fail();
        }

        @Override
        public Optional<Creation<String, Integer>> find(String id) {
            return fail();
        }

        @Override
        public Deletions<String, Integer> reverse() {
            return fail();
        }

        @Override
        public MutableCreations filter(Predicate<? super Creation<String, Integer>> test) {
            return fail();
        }

        @Override
        public MutableCreations filterIdentifiers(Predicate<? super String> test) {
            return fail();
        }

        @Override
        public Collection<Integer> items() {
            return fail();
        }

        @Override
        public Map<String, Integer> asMap() {
            return fail();
        }
    }
}

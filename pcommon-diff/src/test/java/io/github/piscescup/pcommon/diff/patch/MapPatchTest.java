package io.github.piscescup.pcommon.diff.patch;

import io.github.piscescup.pcommon.diff.CollectionDiff;
import io.github.piscescup.pcommon.diff.MapDiff;
import io.github.piscescup.pcommon.diff.change.Creation;
import io.github.piscescup.pcommon.diff.change.Deletion;
import io.github.piscescup.pcommon.diff.change.Modification;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MapPatchTest {
    private static void assertConflictList(List<?> conflicts) {
        assertFalse(conflicts.contains(null));
        assertEquals(-1, conflicts.indexOf(null));
        assertEquals(-1, conflicts.lastIndexOf(null));
        assertThrows(UnsupportedOperationException.class, conflicts::clear);
    }

    @Test
    void comparesChangesInEncounterOrderWithinEachGroup() {
        var items = new LinkedHashMap<String, Integer>();
        items.put("a", 1);
        items.put("b", 2);
        var reversed = items.reversed();
        Map<String, Integer> empty = Map.of();
        var original = Map.of("a", 0, "b", 0);

        var additions = MapDiff.between(empty, items);
        var reordered = MapDiff.between(empty, reversed);
        assertEquals(additions, reordered);
        assertNotEquals(additions.toPatch(), reordered.toPatch());
        assertNotEquals(MapDiff.between(original, items).toPatch(), MapDiff.between(original, reversed).toPatch());
        assertNotEquals(MapDiff.between(items, empty).toPatch(), MapDiff.between(reversed, empty).toPatch());
        assertEquals(additions.toPatch(), additions.toPatch().reverse().reverse());
    }

    @Test
    void comparesRecordedValuesAndRecomputesHashesForShallowSnapshots() {
        var value = new ArrayList<>(List.of(1));
        var patch = MapDiff.between(Map.of("k", List.of(0)), Map.of("k", value)).toPatch();
        var other = MapDiff.between(Map.of("k", List.of(0)), Map.of("k", List.of(1, 2))).toPatch();
        assertNotEquals(patch, other);
        assertNotEquals(patch, patch.reverse());
        assertNotEquals(patch, null);
        assertNotEquals(patch, "patch");
        assertEquals(patch.hashCode(), patch.reverse().reverse().hashCode());
        value.add(2);
        assertEquals(patch, other);
        assertEquals(other.hashCode(), patch.hashCode());
    }

    @Test
    void retainsTargetOrderAndReversesMappingsWithoutReconstructingPositions() {
        var before = new LinkedHashMap<String, Integer>();
        before.put("dropB", 1);
        before.put("edit", 2);
        before.put("dropA", 3);
        before.put("keep", 4);
        var after = new LinkedHashMap<String, Integer>();
        after.put("addB", 5);
        after.put("keep", 4);
        after.put("addA", 6);
        after.put("edit", 7);
        Patch<Map<String, Integer>> patch = MapPatch.from(MapDiff.between(before, after));
        assertEquals(after, patch.applyTo(before));

        var target = new LinkedHashMap<String, Integer>(16, 0.75f, true);
        target.putAll(before);
        target.put("extra", 8);
        var original = new LinkedHashMap<>(target);
        var result = patch.applyTo(target);
        assertIterableEquals(original.keySet(), target.keySet());
        assertEquals(original, target);
        assertIterableEquals(List.of("edit", "keep", "extra", "addB", "addA"), result.keySet());
        assertEquals(8, result.get("extra"));
        assertThrows(UnsupportedOperationException.class, () -> result.put("new", 0));
        assertThrows(UnsupportedOperationException.class, () -> result.entrySet().iterator().next().setValue(0));

        var restored = patch.reverse().applyTo(result);
        assertEquals(original, restored);
        assertIterableEquals(List.of("edit", "keep", "extra", "dropB", "dropA"), restored.keySet());
        assertEquals(result, patch.reverse().reverse().applyTo(original));
        target.clear();
        assertEquals(8, result.get("extra"));
    }

    @Test
    void roundTripsNullKeysAndValuesForEachKindOfChange() {
        var before = new LinkedHashMap<String, String>();
        before.put(null, null);
        before.put("remove", null);
        before.put("clear", "old");
        var after = new LinkedHashMap<String, String>();
        after.put("create", null);
        after.put("clear", null);
        after.put(null, "new");

        var patch = MapDiff.between(before, after).toPatch();
        assertEquals("MapPatch[created=1, modified=2, deleted=1]", patch.toString());
        assertEquals(patch, patch.reverse().reverse());
        assertEquals(patch.hashCode(), patch.reverse().reverse().hashCode());
        assertTrue(patch.canApplyTo(before));
        assertTrue(patch.conflicts(before).isEmpty());
        assertConflictList(patch.conflicts(before));
        assertEquals(after, patch.applyTo(before));
        assertEquals(before, patch.reverse().applyTo(after));
        assertFalse(patch.canApplyTo(after));
        assertEquals(4, patch.conflicts(after).size());
    }

    @Test
    void preflightsAllGroupsAndDistinguishesMissingKeysFromPresentNulls() {
        var before = new LinkedHashMap<String, Integer>();
        before.put("removed", null);
        before.put("changed", 1);
        before.put("modified", null);
        var after = new LinkedHashMap<String, Integer>();
        after.put("modified", 2);
        after.put(null, 3);
        after.put("added", null);
        var patch = MapDiff.between(before, after).toPatch();
        var target = new LinkedHashMap<String, Integer>();
        target.put("changed", null);
        target.put("added", null);
        target.put(null, null);
        var original = new LinkedHashMap<>(target);

        var conflicts = patch.conflicts(target);
        assertEquals(List.of(
            new PatchConflict<>(new Creation<>(null, 3), true, null),
            new PatchConflict<>(new Creation<>("added", null), true, null),
            new PatchConflict<>(new Modification<>("modified", null, 2), false, null),
            new PatchConflict<>(new Deletion<>("removed", null), false, null),
            new PatchConflict<>(new Deletion<>("changed", 1), true, null)
        ), conflicts);
        assertConflictList(conflicts);
        var creation = conflicts.getFirst();
        assertNull(creation.identifier());
        assertFalse(creation.expectedPresent());
        assertNull(creation.expectedValue());
        assertTrue(creation.actualPresent());
        assertNull(creation.actualValue());
        var modification = conflicts.get(2);
        assertTrue(modification.expectedPresent());
        assertNull(modification.expectedValue());
        assertFalse(modification.actualPresent());
        assertEquals(1, conflicts.getLast().expectedValue());
        assertFalse(patch.canApplyTo(target));

        var failure = assertThrows(PatchConflictException.class, () -> patch.applyTo(target));
        assertTrue(failure.getMessage().contains("5"));
        assertEquals(conflicts, failure.conflicts());
        assertConflictList(failure.conflicts());
        assertEquals(original, target);
        assertEquals(original, patch.applyTo(target, ConflictPolicy.SKIP));
        assertEquals(after, patch.applyTo(target, ConflictPolicy.OVERWRITE));
        assertEquals(original, target);
    }

    @Test
    void overwritesSubtypeTargetsWithoutComparingOldValues() {
        record Unreadable() {
            @Override
            public boolean equals(Object other) {
                return fail("Unexpected comparison");
            }
        }
        var before = Map.of("edit", new Unreadable(), "drop", new Unreadable());
        var patch = MapDiff.<CharSequence, Object>between(before, Map.of("edit", "new"), (_, _) -> false).toPatch();
        Map<String, String> target = Map.of("edit", "old", "drop", "old");
        assertEquals(Map.of("edit", "new"), patch.applyTo(target, ConflictPolicy.OVERWRITE));
    }

    @Test
    void rejectsConflictsThatMatchTheExpectedPresenceAndValue() {
        assertThrows(IllegalArgumentException.class, () -> new PatchConflict<>(new Creation<>("k", 1), false, null));
        assertThrows(IllegalArgumentException.class, () -> new PatchConflict<>(new Deletion<>("k", 1), true, 1));
        assertThrows(IllegalArgumentException.class,
            () -> new PatchConflict<>(new Modification<>("k", null, 1), true, null));
    }

    @Test
    void skipsOnlyConflictsAndOverwritesMissingModificationsAfterCreations() {
        var before = Map.of("update", 1, "missing", 2, "drop", 3, "edited", 4);
        var after = Map.of("update", 10, "missing", 20, "new", 30, "taken", 40);
        var patch = MapDiff.between(before, after).toPatch();
        var target = new LinkedHashMap<String, Integer>();
        target.put("taken", 5);
        target.put("edited", 6);
        target.put("update", 1);
        target.put("drop", 3);
        var original = new LinkedHashMap<>(target);

        var failure = assertThrows(PatchConflictException.class, () -> patch.applyTo(target, ConflictPolicy.FAIL));
        assertEquals(List.of("taken", "missing", "edited"),
            failure.conflicts().stream().map(PatchConflict::identifier).toList());
        assertEquals(original, target);
        var skipped = patch.applyTo(target, ConflictPolicy.SKIP);
        assertEquals(Map.of("taken", 5, "edited", 6, "update", 10, "new", 30), skipped);
        assertIterableEquals(List.of("taken", "edited", "update", "new"), skipped.keySet());
        var overwritten = patch.applyTo(target, ConflictPolicy.OVERWRITE);
        assertEquals(after, overwritten);
        assertIterableEquals(List.of("taken", "update", "new", "missing"), overwritten.keySet());
        assertEquals(original, target);
    }

    @Test
    void checksOnlyRecordedChangesAndRequiresExactOriginalValues() {
        var before = Map.of("name", "bob", "mode", "dev", "filtered", "old");
        var after = Map.of("name", "Alice", "mode", "DEV", "filtered", "new");
        var patch = MapDiff.between(before, after, String::equalsIgnoreCase)
            .filterIdentifiers(id -> !id.equals("filtered")).toPatch();
        var target = Map.of("name", "BOB", "mode", "test");
        var conflict = patch.conflicts(target).getFirst();
        assertEquals("bob", conflict.expectedValue());
        assertEquals("BOB", conflict.actualValue());
        assertTrue(conflict.expectedPresent());
        assertTrue(conflict.actualPresent());
        var failure = assertThrows(PatchConflictException.class, () -> patch.applyTo(target));
        assertTrue(failure.getMessage().contains("name"));
        assertEquals(Map.of("name", "Alice", "mode", "test"), patch.applyTo(target, ConflictPolicy.OVERWRITE));
        assertEquals(Map.of("name", "Alice", "mode", "dev", "filtered", "old"), patch.applyTo(before));
    }

    @Test
    void usesStandardKeyEqualityAndRejectsDuplicateEqualKeysUnderEveryPolicy() {
        var patch = MapDiff.between(Map.of("a", 1), Map.of("a", 2)).toPatch();
        var target = new TreeMap<String, Integer>(String.CASE_INSENSITIVE_ORDER);
        target.put("A", 1);
        assertFalse(patch.canApplyTo(target));
        var failure = assertThrows(PatchConflictException.class, () -> patch.applyTo(target));
        assertTrue(failure.getMessage().contains("missing"));
        assertEquals(Map.of("A", 1, "a", 2), patch.applyTo(target, ConflictPolicy.OVERWRITE));

        var duplicate = new IdentityHashMap<String, Integer>();
        duplicate.put(new String("k"), null);
        duplicate.put(new String("k"), null);
        assertThrows(IllegalArgumentException.class, () -> patch.canApplyTo(duplicate));
        assertThrows(IllegalArgumentException.class, () -> patch.conflicts(duplicate));
        for (var policy : ConflictPolicy.values()) {
            assertThrows(IllegalArgumentException.class, () -> patch.applyTo(duplicate, policy));
        }
    }

    @Test
    void emptyPatchesStillProduceIndependentReadOnlyShallowSnapshots() {
        var patch = MapDiff.<String, List<Integer>>between(Map.of(), Map.of()).toPatch();
        assertEquals(patch, patch.reverse());
        assertEquals(patch.hashCode(), patch.reverse().hashCode());
        assertEquals("MapPatch[created=0, modified=0, deleted=0]", patch.toString());
        var item = new ArrayList<>(List.of(1));
        var target = new LinkedHashMap<String, List<Integer>>();
        target.put(null, item);
        var result = patch.applyTo(target);
        target.clear();
        assertSame(item, result.get(null));
        assertThrows(UnsupportedOperationException.class, result::clear);
        assertTrue(patch.reverse().canApplyTo(result));
    }

    @Test
    void derivesUndoFromActualResultsWhenAConflictPolicyChangesThePlan() {
        var patch = MapDiff.between(Map.of("a", 1), Map.of("a", 2, "b", 3)).toPatch();
        var target = Map.of("a", 4, "b", 3);
        var skipped = patch.applyTo(target, ConflictPolicy.SKIP);
        assertEquals(target, skipped);
        assertTrue(MapDiff.between(skipped, target).isEmpty());
        var overwritten = patch.applyTo(target, ConflictPolicy.OVERWRITE);
        assertEquals(Map.of("a", 1), patch.reverse().applyTo(overwritten));
        assertEquals(target, MapDiff.between(overwritten, target).toPatch().applyTo(overwritten));
    }

    @Test
    void conflictExceptionCanTravelWithoutSerializingUserObjects() throws Exception {
        var patch = MapDiff.between(Map.<String, Object>of(), Map.of("occupied", new Object())).toPatch();
        var failure = assertThrows(PatchConflictException.class,
            () -> patch.applyTo(Map.of("occupied", new Object())));
        assertEquals(1, failure.conflicts().size());
        var bytes = new ByteArrayOutputStream();
        try (var out = new ObjectOutputStream(bytes)) {
            out.writeObject(failure);
        }
        try (var in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            var restored = assertInstanceOf(PatchConflictException.class, in.readObject());
            assertEquals(failure.getMessage(), restored.getMessage());
            assertTrue(restored.conflicts().isEmpty());
            assertConflictList(restored.conflicts());
        }
    }

    @Test
    void acceptsCountDifferencesAndValidatesArguments() {
        var patch = CollectionDiff.byCount(List.of("a", "a", "b"), List.of("a", "c")).toPatch();
        var before = Map.of("a", 2L, "b", 1L);
        assertEquals(Map.of("a", 1L, "c", 1L), patch.applyTo(before));
        assertThrows(NullPointerException.class, () -> MapPatch.from(null));
        assertThrows(NullPointerException.class, () -> patch.conflicts(null));
        assertThrows(NullPointerException.class, () -> patch.canApplyTo(null));
        assertThrows(NullPointerException.class, () -> patch.applyTo(null));
        assertThrows(NullPointerException.class, () -> patch.applyTo(before, null));
        assertThrows(NullPointerException.class, () -> new PatchConflict<>(null, true, 1));
        assertThrows(IllegalArgumentException.class, () -> new PatchConflict<>(new Deletion<>("x", 1), false, 1));
    }
}

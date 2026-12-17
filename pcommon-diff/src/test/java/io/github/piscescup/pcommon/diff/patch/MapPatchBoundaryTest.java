package io.github.piscescup.pcommon.diff.patch;

import io.github.piscescup.pcommon.diff.MapDiff;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MapPatchBoundaryTest {
    @Test
    void distinguishesAPatchFromItsProperPrefixInBothDirections() {
        var after = new LinkedHashMap<String, Integer>();
        after.put(null, null);
        after.put("extra", 1);
        var diff = MapDiff.between(Map.<String, Integer>of(), after);
        var full = diff.toPatch();
        var prefix = diff.filterIdentifiers(key -> key == null).toPatch();

        assertEquals(full, diff.toPatch());
        assertNotEquals(prefix, full);
        assertNotEquals(full, prefix);
        assertNotEquals(prefix.reverse(), full.reverse());
    }

    @Test
    void checksEveryPolicyForAllSingleKeyTransitionsIncludingAbsenceAndExplicitNull() {
        List<Map<String, Integer>> states = List.of(Collections.emptyMap(), Collections.singletonMap(null, null),
            Collections.singletonMap(null, Integer.MIN_VALUE), Collections.singletonMap(null, Integer.MAX_VALUE));
        for (var before : states) {
            for (var after : states) {
                var patch = MapDiff.between(before, after).toPatch();
                for (var target : states) {
                    String scenario = before + " -> " + after + " on " + target;
                    boolean changed = !before.equals(after);
                    boolean conflict = changed && !before.equals(target);
                    var result = changed ? after : target;
                    assertEquals(!conflict, patch.canApplyTo(target), scenario);
                    assertEquals(result, patch.applyTo(target, ConflictPolicy.OVERWRITE), scenario);
                    assertEquals(conflict ? target : result, patch.applyTo(target, ConflictPolicy.SKIP), scenario);

                    var conflicts = patch.conflicts(target);
                    if (conflict) {
                        var failure = assertThrows(PatchConflictException.class, () -> patch.applyTo(target), scenario);
                        assertEquals(conflicts, failure.conflicts(), scenario);
                        assertEquals(1, conflicts.size(), scenario);
                        var entry = conflicts.getFirst();
                        assertNull(entry.identifier(), scenario);
                        assertEquals(!before.isEmpty(), entry.expectedPresent(), scenario);
                        assertEquals(before.get(null), entry.expectedValue(), scenario);
                        assertEquals(!target.isEmpty(), entry.actualPresent(), scenario);
                        assertEquals(target.get(null), entry.actualValue(), scenario);
                    } else {
                        assertTrue(conflicts.isEmpty(), scenario);
                        var applied = patch.applyTo(target);
                        assertEquals(result, applied, scenario);
                        assertEquals(target, patch.reverse().applyTo(applied), scenario);
                    }
                }
            }
        }
    }

    @Test
    void isolatesConflictsAndPreservesOrderWhenEveryKeyHasTheSameHash() {
        record Key(int id) {
            @Override
            public int hashCode() {
                return 0;
            }
        }
        var before = new LinkedHashMap<Key, Integer>();
        var after = new LinkedHashMap<Key, Integer>();
        before.put(null, 0);
        after.put(null, 0);
        // Keys 0..31 disappear, 32..63 change and 64..95 appear.
        for (int i = 0; i < 64; i++) {
            before.put(new Key(i), i);
            after.put(new Key(i + 32), -i);
        }
        var patch = MapDiff.between(before, after).toPatch();
        var applied = patch.applyTo(before);
        assertIterableEquals(after.entrySet(), applied.entrySet());
        assertEquals(before, patch.reverse().applyTo(applied));

        var target = new LinkedHashMap<>(before);
        target.put(new Key(7), -1);
        target.remove(new Key(47));
        target.put(new Key(77), null);
        assertEquals(List.of(new Key(77), new Key(47), new Key(7)),
            patch.conflicts(target).stream().map(PatchConflict::identifier).toList());
        var partial = new LinkedHashMap<>(after);
        partial.put(new Key(7), -1);
        partial.remove(new Key(47));
        partial.put(new Key(77), null);
        assertEquals(partial, patch.applyTo(target, ConflictPolicy.SKIP));
        assertEquals(after, patch.applyTo(target, ConflictPolicy.OVERWRITE));
    }

    @Test
    void canApplyToStopsAtTheFirstConflictWithinAGroup() {
        record Unchecked() {
            @Override
            public boolean equals(Object other) {
                return fail("Compared a later value");
            }
        }
        var before = Map.<String, Object>of("missing", 1, "edit", new Unchecked(), "drop", new Unchecked());
        var after = new LinkedHashMap<String, Integer>();
        after.put("missing", 2);
        after.put("edit", 3);
        var patch = MapDiff.between(before, after, (_, _) -> false).toPatch();
        assertFalse(patch.canApplyTo(Map.of("edit", 4, "drop", 5)));
    }

    @Test
    void writesDistinctButEqualReferencesWhenTheComparisonRequestedAReplacement() {
        var original = new String("equal");
        var replacement = new String("equal");
        var target = Map.of("key", original);
        var patch = MapDiff.between(target, Map.of("key", replacement), (a, b) -> a == b).toPatch();
        for (var policy : ConflictPolicy.values()) {
            var result = patch.applyTo(target, policy);
            assertSame(replacement, result.get("key"));
            assertSame(original, patch.reverse().applyTo(result, policy).get("key"));
        }
    }
}

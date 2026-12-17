package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.contract.diff.Difference;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SetDiffTest {
    @Test
    void comparesAdditionsAndRemovalsSeparatelyRegardlessOfOrder() {
        var before = new LinkedHashSet<>(Arrays.asList("old", null));
        var after = new LinkedHashSet<>(List.of("a", "b", "c"));
        var diff = SetDiff.between(before, after);
        var reordered = SetDiff.between(before.reversed(), after.reversed());
        assertEquals(diff, reordered);
        assertEquals(diff.hashCode(), reordered.hashCode());
        assertEquals("SetDiff[created=3, deleted=2]", diff.toString());
        assertNotEquals(diff, null);
        assertNotEquals(diff, diff.created());
        assertNotEquals(diff, diff.reverse());
        assertNotEquals(diff, SetDiff.between(before, Set.of("a", "b", "d")));
        assertNotEquals(diff, SetDiff.between(Set.of("old"), after));
        assertEquals(SetDiff.between(before, before), SetDiff.between(after, after));
    }

    @Test
    void capturesOrderedMembershipChangesWithoutModifications() {
        var before = new LinkedHashSet<>(Arrays.asList("x", "y", null));
        var after = new LinkedHashSet<>(List.of("z", "y", "a"));
        Difference<String> diff = SetDiff.between(before, after);
        assertTrue(SetDiff.between(before, before).isEmpty());
        before.clear();
        after.clear();

        assertIterableEquals(List.of("z", "a"), diff.created());
        assertIterableEquals(Arrays.asList("x", null), diff.deleted());
        assertTrue(diff.modified().isEmpty());
        assertFalse(diff.modified().contains(null));
        assertEquals(4L, diff.size());
        assertThrows(UnsupportedOperationException.class, diff.created()::clear);
        assertThrows(UnsupportedOperationException.class, diff.modified()::clear);
        assertThrows(UnsupportedOperationException.class, diff.deleted()::clear);
    }

    @Test
    void rejectsMissingInputs() {
        assertThrows(NullPointerException.class, () -> SetDiff.between(null, Set.of()));
        assertThrows(NullPointerException.class, () -> SetDiff.between(Set.of(), null));
    }
}

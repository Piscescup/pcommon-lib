package io.github.piscescup.pcommon.contract;

import io.github.piscescup.pcommon.contract.diff.Diffable;
import io.github.piscescup.pcommon.contract.diff.Difference;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.*;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class SnapshotTest {
    @Test
    void countsMoreThanFourBillionChangesWithoutOverflowOrMaterializingTheKeys() {
        class KeyRange extends AbstractSet<Long> {
            private final long start;

            KeyRange(long start) {
                this.start = start;
            }

            @Override
            public int size() {
                return Integer.MAX_VALUE;
            }

            @Override
            public Iterator<Long> iterator() {
                return LongStream.range(start, start + size()).iterator();
            }
        }
        record Changes(Set<Long> created, Set<Long> modified, Set<Long> deleted) implements Difference<Long> {
        }
        long size = Integer.MAX_VALUE;
        var changes = new Changes(new KeyRange(0), new KeyRange(size), new KeyRange(2 * size));
        assertFalse(changes.isEmpty());
        assertEquals(6_442_450_941L, changes.size());
    }

    @Test
    void capturesWithoutImposingAComparisonResultOrCheckedException() {
        var values = new ArrayList<>(List.of(1, 2));
        Snapshotable<List<Integer>, RuntimeException> source = () -> List.copyOf(values);
        var before = source.snapshot();
        values.add(3);
        Diffable<List<Integer>, Integer> growth = after -> after.size() - before.size();
        assertEquals(1, growth.diff(source.snapshot()));
        assertEquals(List.of(1, 2), before);
    }

    @Test
    void propagatesTheCaptureFailure() {
        var failure = new IOException();
        Snapshotable<String, IOException> source = () -> {
            throw failure;
        };
        assertSame(failure, assertThrows(IOException.class, source::snapshot));
    }

    @Test
    void countsChangedKeysAcrossAllThreeGroups() {
        record Settings(Set<String> created, Set<String> modified, Set<String> deleted)
            implements Difference<String> {
        }
        var none = Set.<String>of();
        var empty = new Settings(none, none, none);
        assertTrue(empty.isEmpty());
        assertFalse(empty.hasChanges());
        assertEquals(0L, empty.size());
        var changed = Set.of("host");
        for (var single : List.of(new Settings(changed, none, none),
            new Settings(none, changed, none),
            new Settings(none, none, changed))) {
            assertFalse(single.isEmpty());
            assertTrue(single.hasChanges());
            assertEquals(1L, single.size());
        }
        var edits = new Settings(Set.of("host", "port"), Set.of("user"), Set.of("path"));
        assertFalse(edits.isEmpty());
        assertEquals(4, edits.size());
    }

    @Test
    void acceptsDistinctSubtypesForEachChangeGroup() {
        record Counts(List<Integer> created, List<Long> modified, List<Double> deleted)
            implements Difference<Number> {
        }
        Difference<Number> counts = new Counts(List.of(1), List.of(2L), List.of(3.0));
        assertEquals(List.of(1), counts.created());
        assertEquals(List.of(2L), counts.modified());
        assertEquals(List.of(3.0), counts.deleted());
        assertEquals(3L, counts.size());
    }

    @Test
    void countsEveryOccurrenceWithinAndAcrossGroups() {
        record Lines(Collection<String> created, Collection<String> modified, Collection<String> deleted)
            implements Difference<String> {
        }
        var changes = new Lines(List.of("a", "a"), List.of("a"), List.of("a", "b", "b"));
        assertTrue(changes.hasChanges());
        assertFalse(changes.isEmpty());
        assertEquals(6L, changes.size());
    }
}

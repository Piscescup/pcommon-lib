package io.github.piscescup.pcommon.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class SnapshotTest {
    @Test
    void countsMoreThanFourBillionChangesWithoutOverflowOrMaterializingTheKeys() {
        class KeyRange extends AbstractSet<Long> {
            private final long start;

            KeyRange(long start) { this.start = start; }
            @Override public int size() { return Integer.MAX_VALUE; }
            @Override public Iterator<Long> iterator() { return LongStream.range(start, start + size()).iterator(); }
        }
        record Changes(Set<Long> created, Set<Long> modified, Set<Long> deleted) implements ChangeSet<Long> {}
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
        Snapshotable<String, IOException> source = () -> { throw failure; };
        assertSame(failure, assertThrows(IOException.class, source::snapshot));
    }

    @Test
    void countsChangedKeysAcrossAllThreeGroups() {
        record Settings(Set<String> created, Set<String> modified, Set<String> deleted)
                implements ChangeSet<String> {}
        var none = Set.<String>of();
        assertTrue(new Settings(none, none, none).isEmpty());
        assertFalse(new Settings(none, none, Set.of("host")).isEmpty());
        assertFalse(new Settings(none, Set.of("host"), none).isEmpty());
        var edits = new Settings(Set.of("host", "port"), Set.of("user"), Set.of("path"));
        assertFalse(edits.isEmpty());
        assertEquals(4, edits.size());
    }
}

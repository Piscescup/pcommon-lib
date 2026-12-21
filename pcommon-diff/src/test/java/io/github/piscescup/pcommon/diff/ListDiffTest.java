package io.github.piscescup.pcommon.diff;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.*;

import static io.github.piscescup.pcommon.diff.Edit.Kind.*;
import static org.junit.jupiter.api.Assertions.*;

class ListDiffTest {
    @Test
    void findsAShortestScriptAndItsInverseForRandomSmallLists() {
        var random = new Random(0x71107);
        for (int t = 0; t < 1600; t++) {
            var before = randomList(random);
            var after = randomList(random);
            int expected = distance(before, after);
            var diff = ListDiff.between(before, after, expected);
            assertEquals(expected, diff.distance(), () -> before + " -> " + after);
            assertEquals(before.equals(after), diff.isEmpty());
            checkSteps(before, after, diff);
            checkSteps(after, before, diff.reverse());
            assertEquals(diff.edits(), diff.reverse().reverse().edits());
            if (expected > 0) {
                assertThrows(DiffLimitExceededException.class, () -> ListDiff.between(before, after, expected - 1));
            }
        }
    }

    private static List<Integer> randomList(Random random) {
        List<Integer> values = new LinkedList<>();
        for (int n = random.nextInt(18); n > 0; n--) {
            int value = random.nextInt(4);
            values.add(value == 0 ? null : value);
        }
        return values;
    }

    private static <T> void checkSteps(List<T> before, List<T> after, ListDiff<T> diff) {
        int x = 0;
        int y = 0;
        for (var edit : diff.edits()) {
            assertEquals(x, edit.beforeIndex());
            assertEquals(y, edit.afterIndex());
            if (edit.kind() != INSERT) assertEquals(before.get(x++), edit.value());
            if (edit.kind() != DELETE) assertEquals(after.get(y++), edit.value());
        }
        assertEquals(before.size(), x);
        assertEquals(after.size(), y);
    }

    private static int distance(List<?> a, List<?> b) {
        int[][] d = new int[a.size() + 1][b.size() + 1];
        for (int i = 0; i <= a.size(); i++) d[i][0] = i;
        for (int j = 0; j <= b.size(); j++) d[0][j] = j;
        for (int i = 1; i <= a.size(); i++) {
            for (int j = 1; j <= b.size(); j++) {
                d[i][j] = Objects.equals(a.get(i - 1), b.get(j - 1)) ? d[i - 1][j - 1]
                    : 1 + Math.min(d[i - 1][j], d[i][j - 1]);
            }
        }
        return d[a.size()][b.size()];
    }

    @Test
    void groupsOverlappingAndTouchingContextsWithoutDuplicatingKeeps() {
        var before = new ArrayList<>(List.of("a", "b", "c", "d", "e", "f", "g", "h", "i"));
        var after = List.of("a", "C", "c", "d", "E", "f", "g", "h", "Z");
        var diff = ListDiff.between(before, after);
        before.clear();
        assertEquals(3, diff.hunks(0).size());
        var hunks = diff.hunks(1);
        assertEquals(2, hunks.size());
        assertEquals(0, hunks.getFirst().beforeStart());
        assertEquals(6, hunks.getFirst().beforeCount());
        assertEquals(7, hunks.getLast().afterStart());
        assertEquals(2, hunks.getLast().afterCount());
        assertEquals(diff.edits(), diff.hunks(Integer.MAX_VALUE).getFirst().edits());
        assertThrows(UnsupportedOperationException.class, hunks::clear);
        assertThrows(UnsupportedOperationException.class, diff.edits()::clear);
        assertThrows(UnsupportedOperationException.class, hunks.getFirst().edits()::clear);
        assertTrue(ListDiff.between(after, after, 0).hunks(1).isEmpty());

        var added = ListDiff.between(List.of(), after).hunks(0).getFirst();
        assertEquals(0, added.beforeCount());
        assertEquals(after.size(), added.afterCount());
        assertEquals(0, ListDiff.between(after, List.of()).hunks(0).getFirst().afterCount());
    }

    @Test
    void distanceUsesTheSameSnapshotsAsTheEmittedEdits() {
        var before = new ArrayList<Object>();
        var after = new ArrayList<Object>();
        class Item {
            @Override
            public boolean equals(Object other) {
                before.add("added during comparison");
                after.clear();
                after.addAll(List.of("one", "two"));
                return other instanceof Item;
            }

            @Override
            public int hashCode() {
                return 0;
            }
        }
        before.add(new Item());
        after.add(new Item());
        var diff = ListDiff.between(before, after);
        assertEquals(KEEP, diff.edits().getFirst().kind());
        assertTrue(diff.isEmpty());
        assertEquals(0, diff.distance());
        assertEquals(0, diff.reverse().distance());
    }

    @Test
    void frontiersGrowWithDistanceAndKeepBothSetsOfDiagonalsCentered() {
        assertTrue(Myers.frontierLength(0, Integer.MAX_VALUE) < 1024);
        assertTrue(Myers.frontierLength(1 << 29, 1 << 30) > 0);
        assertThrows(DiffLimitExceededException.class, () -> Myers.frontierLength(1 << 30, 1 << 30));

        var random = new Random(171);
        for (int trial = 0; trial < 8; trial++) {
            var before = random.ints(150, 0, 10).boxed().toList();
            var after = random.ints(160 + trial, 0, 10).boxed().toList();
            var diff = ListDiff.between(before, after, Integer.MAX_VALUE);
            assertEquals(distance(before, after), diff.distance());
            checkSteps(before, after, diff);
            checkSteps(after, before, diff.reverse());
        }
    }

    @Test
    void enforcesBudgetsAndHandlesLongCommonRunsAndOneSidedEdits() {
        var items = Collections.nCopies(12000, "a");
        assertThrows(DiffLimitExceededException.class, () -> ListDiff.between(items, List.of()));
        assertThrows(DiffLimitExceededException.class,
            () -> ListDiff.between(items, Collections.nCopies(items.size(), "b"), 64));
        assertThrows(DiffLimitExceededException.class,
            () -> ListDiff.between(items, items, 0, Duration.ZERO));
        assertEquals(12000, ListDiff.between(items, List.of(), Integer.MAX_VALUE).distance());
        assertEquals(12000, ListDiff.between(List.of(), items, 12000).distance());
        assertTrue(ListDiff.between(items, items, 0, Duration.ofSeconds(Long.MAX_VALUE)).isEmpty());
        var changed = new ArrayList<>(items);
        changed.set(5000, "b");
        assertEquals(2, ListDiff.between(items, changed, 2).distance());
        var middle = new ArrayList<>(items);
        middle.addFirst("b");
        middle.addLast("c");
        assertEquals(2, ListDiff.between(items, middle, 2).distance());
    }

    @Test
    void checksBothCursorsWhenConstructingAHunk() {
        var steps = new ArrayList<>(List.of(
            new Edit<>(DELETE, 3, 5, "old"),
            new Edit<>(INSERT, 4, 5, "new"),
            new Edit<>(KEEP, 4, 6, "tail")));
        var hunk = new ListDiff.Hunk<>(steps);
        steps.clear();
        assertEquals(3, hunk.beforeStart());
        assertEquals(5, hunk.afterStart());
        assertEquals(2, hunk.beforeCount());
        assertEquals(2, hunk.afterCount());
        var keep = hunk.edits().getLast();
        assertThrows(IllegalArgumentException.class,
            () -> new ListDiff.Hunk<>(List.of(keep, new Edit<>(INSERT, 1, 7, "x"))));
        assertThrows(IllegalArgumentException.class,
            () -> new ListDiff.Hunk<>(List.of(keep, new Edit<>(DELETE, 5, 8, "x"))));
    }

    @Test
    void rejectsMalformedEditsAndLimits() {
        var empty = List.of();
        assertThrows(IllegalArgumentException.class, () -> new Edit<>(DELETE, -1, 0, null));
        assertThrows(IllegalArgumentException.class, () -> new Edit<>(KEEP, 0, -2, "x"));
        assertThrows(NullPointerException.class, () -> new Edit<>(null, 0, 0, "x"));
        assertThrows(IllegalArgumentException.class, () -> new ListDiff.Hunk<>(List.of()));
        assertThrows(IllegalArgumentException.class, () -> ListDiff.between(empty, empty, -1));
        assertThrows(IllegalArgumentException.class, () -> ListDiff.between(empty, empty, 1, Duration.ofNanos(-1)));
        assertThrows(IllegalArgumentException.class, () -> ListDiff.between(empty, empty).hunks(-1));
    }
}

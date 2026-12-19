package io.github.piscescup.pcommon.diff;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static io.github.piscescup.pcommon.diff.Edit.Kind.*;

/**
 * An immutable, ordered edit script between two lists. Equality follows
 * {@link Objects#equals(Object, Object)} and nulls and duplicates are allowed.
 * A replacement costs one deletion and one insertion.
 *
 * <p>Every step records the source and target indices before advancing.
 * {@link #hunks(int)} omits long runs of unchanged elements for display.
 * Elements are retained by reference and should remain stable.
 *
 * <pre>{@code
 * var diff = ListDiff.between(List.of("a", "b"), List.of("a", "c"));
 * int cost = diff.distance();                // 2
 * var changes = diff.hunks(0).getFirst();    // delete b, insert c
 * }</pre>
 *
 * <p>The default search permits 4,096 edits and ten seconds. A failed search
 * throws {@link DiffLimitExceededException}. Time checks are cooperative and
 * cannot interrupt an individual list or element operation.
 *
 * @implNote Bidirectional Myers search bisects the shortest path. For a combined
 * length N and distance D it takes O(N(D + 1)) time and O(N) space including
 * the input snapshots and output. No matrix of all edit paths is retained.
 * @param <T> the element type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ListDiff<T> {
    private static final int DEFAULT_DISTANCE = 4096;
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);

    private final List<Edit<T>> edits;
    private final int distance;

    private ListDiff(List<Edit<T>> edits, int distance) {
        this.edits = List.copyOf(edits);
        this.distance = distance;
    }

    /**
     * Compares two lists with the default distance and time budgets.
     *
     * @param before the source list
     * @param after  the target list
     * @param <T>    the element type
     * @return a shortest script, including unchanged elements
     * @throws DiffLimitExceededException if a budget is exceeded
     */
    public static <T> ListDiff<T> between(List<? extends T> before, List<? extends T> after) {
        return between(before, after, DEFAULT_DISTANCE);
    }

    /**
     * Compares two lists with the default timeout.
     *
     * @param before      the source list
     * @param after       the target list
     * @param maxDistance the inclusive insert/delete limit
     * @param <T>         the element type
     * @return a shortest script
     * @throws IllegalArgumentException if the distance limit is negative
     * @throws DiffLimitExceededException if a budget is exceeded
     */
    public static <T> ListDiff<T> between(List<? extends T> before, List<? extends T> after, int maxDistance) {
        return between(before, after, maxDistance, DEFAULT_TIMEOUT);
    }

    /**
     * Compares two lists within explicit budgets. Zero distance allows only
     * equal lists. A zero timeout expires immediately.
     *
     * @param before      the source list
     * @param after       the target list
     * @param maxDistance the inclusive insert/delete limit
     * @param timeout     the non-negative time budget
     * @param <T>         the element type
     * @return a shortest script
     * @throws IllegalArgumentException if either limit is negative
     * @throws DiffLimitExceededException if a budget is exceeded
     */
    public static <T> ListDiff<T> between(List<? extends T> before, List<? extends T> after,
                                          int maxDistance, Duration timeout) {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");
        if (maxDistance < 0 || timeout.isNegative()) throw new IllegalArgumentException("Negative diff limit");
        var search = new Myers<T>(before, after, maxDistance, timeout);
        List<Edit<T>> edits = search.compute();
        int distance = (edits.size() - before.size()) + (edits.size() - after.size());
        return new ListDiff<>(edits, distance);
    }

    /**
     * Returns all operations in traversal order.
     *
     * @return an immutable list of steps
     */
    public List<Edit<T>> edits() {
        return edits;
    }

    /**
     * Counts inserted and deleted elements, excluding keeps.
     *
     * @return the edit distance
     */
    public int distance() {
        return distance;
    }

    /**
     * Checks for the absence of changes, even if the script contains keeps.
     *
     * @return whether the lists compare equal
     */
    public boolean isEmpty() {
        return distance == 0;
    }

    /**
     * Swaps the roles of source and target without recomputing a path.
     *
     * @return the inverse script
     */
    public ListDiff<T> reverse() {
        return new ListDiff<>(edits.stream().map(Edit::reverse).toList(), distance);
    }

    /**
     * Groups changes with up to the requested number of surrounding keeps.
     * Touching or overlapping context windows become a single hunk.
     *
     * @param contextLines the number of elements of context on each side
     * @return immutable, non-overlapping hunks in source order
     * @throws IllegalArgumentException if the context is negative
     */
    public List<Hunk<T>> hunks(int contextLines) {
        if (contextLines < 0) throw new IllegalArgumentException("Negative context");
        var result = new ArrayList<Hunk<T>>();
        int start = -1;
        int end = -1;
        for (int i = 0; i < edits.size(); i++) {
            if (edits.get(i).kind() == KEEP) continue;
            int left = Math.max(0, i - contextLines);
            if (left > end) {
                if (start >= 0) result.add(new Hunk<>(edits.subList(start, end)));
                start = left;
            }
            end = (int) Math.min(edits.size(), (long) i + contextLines + 1);
        }
        if (start >= 0) result.add(new Hunk<>(edits.subList(start, end)));
        return List.copyOf(result);
    }

    /**
     * A contiguous group of changes and surrounding context. Counts include
     * the unchanged elements in the window.
     *
     * @param <T>   the element type
     * @param edits a nonempty list of consecutive operations
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public record Hunk<T>(List<Edit<T>> edits) {
        /**
         * Takes an immutable snapshot of consecutive operations. Each step
         * must begin where the preceding step left both cursors.
         *
         * @param edits the operations in traversal order
         * @throws NullPointerException if the list or an operation is null
         * @throws IllegalArgumentException if the list is empty or the cursors are discontinuous
         */
        public Hunk {
            edits = List.copyOf(edits);
            if (edits.isEmpty()) throw new IllegalArgumentException("Empty hunk");
            long before = edits.getFirst().beforeIndex();
            long after = edits.getFirst().afterIndex();
            for (var edit : edits) {
                if (edit.beforeIndex() != before || edit.afterIndex() != after) {
                    throw new IllegalArgumentException("Nonconsecutive edits in hunk");
                }
                if (edit.kind() != INSERT) before++;
                if (edit.kind() != DELETE) after++;
            }
        }

        /**
         * Locates the first operation in the source sequence.
         *
         * @return the zero-based source cursor before the first operation
         */
        public int beforeStart() {
            return edits.getFirst().beforeIndex();
        }

        /**
         * Locates the first operation in the target sequence.
         *
         * @return the zero-based target cursor before the first operation
         */
        public int afterStart() {
            return edits.getFirst().afterIndex();
        }

        /**
         * Counts kept and deleted elements in this window.
         *
         * @return the number of source elements, or zero for a pure insertion
         */
        public int beforeCount() {
            var last = edits.getLast();
            return last.beforeIndex() - beforeStart() + (last.kind() == INSERT ? 0 : 1);
        }

        /**
         * Counts kept and inserted elements in this window.
         *
         * @return the number of target elements, or zero for a pure deletion
         */
        public int afterCount() {
            var last = edits.getLast();
            return last.afterIndex() - afterStart() + (last.kind() == DELETE ? 0 : 1);
        }
    }
}

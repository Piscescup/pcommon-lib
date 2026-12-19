package io.github.piscescup.pcommon.diff;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static io.github.piscescup.pcommon.diff.Edit.Kind.*;

/**
 * Finds the midpoint of a shortest edit path by advancing diagonals from
 * both ends. Each half is then solved using the same two frontier arrays.
 *
 * @implNote Coordinates within a search are relative to its own starting
 * corner. Diagonal k carries the largest reachable x with y equal to x - k.
 * The reverse search uses the opposite corner, so its corresponding diagonal
 * is n - m - k. Unreachable diagonals hold -1.
 * @param <T> the element type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class Myers<T> {
    private final long started = System.nanoTime();
    private final long timeoutNanos;
    private final List<T> source;
    private final List<T> target;
    private final List<Edit<T>> edits = new ArrayList<>();
    private final int limit;
    private int[] forward;
    private int[] backward;
    private int center;
    private int operations;

    Myers(List<? extends T> before, List<? extends T> after, int limit, Duration timeout) {
        timeoutNanos = timeout.compareTo(Duration.ofNanos(Long.MAX_VALUE)) > 0 ? Long.MAX_VALUE : timeout.toNanos();
        checkTime();
        if (Math.abs(before.size() - after.size()) > limit) throw tooDistant();
        source = new ArrayList<>(before);
        target = new ArrayList<>(after);
        this.limit = limit;
    }

    /**
     * Traverses subpaths in source order, emitting each edit exactly once.
     *
     * @return a complete shortest path
     */
    List<Edit<T>> compute() {
        solve(0, source.size(), 0, target.size(), limit);
        checkTime();
        return edits;
    }

    private void solve(int x, int endX, int y, int endY, int budget) {
        while (x < endX && y < endY && Objects.equals(source.get(x), target.get(y))) {
            tick();
            edits.add(new Edit<>(KEEP, x, y, source.get(x)));
            x++;
            y++;
        }
        int suffix = 0;
        while (x < endX && y < endY && Objects.equals(source.get(endX - 1), target.get(endY - 1))) {
            tick();
            endX--;
            endY--;
            suffix++;
        }
        int n = endX - x;
        int m = endY - y;
        if (Math.abs(n - m) > budget) throw tooDistant();
        if (n == 0 || m == 0) {
            for (; x < endX; x++) {
                tick();
                edits.add(new Edit<>(DELETE, x, y, source.get(x)));
            }
            for (; y < endY; y++) {
                tick();
                edits.add(new Edit<>(INSERT, x, y, target.get(y)));
            }
        } else {
            var split = bisect(x, endX, y, endY, budget);
            solve(x, split.x, y, split.y, split.left);
            solve(split.x, endX, split.y, endY, split.right);
        }
        for (int i = 0; i < suffix; i++) {
            tick();
            edits.add(new Edit<>(KEEP, endX + i, endY + i, source.get(endX + i)));
        }
    }

    private record Split(int x, int y, int left, int right) {
    }

    private Split bisect(int startX, int endX, int startY, int endY, int budget) {
        int n = endX - startX;
        int m = endY - startY;
        int delta = n - m;
        boolean odd = (delta & 1) != 0;
        int maxDepth = (int) ((Math.min(budget, (long) n + m) + 1) / 2);
        if (forward == null) {
            center = maxDepth;
            forward = new int[2 * center + 1];
            backward = new int[forward.length];
        }
        for (int depth = 0; depth <= maxDepth; depth++) {
            for (int k = -depth; k <= depth; k += 2) {
                tick();
                int x = advance(forward, depth, k, n, m);
                if (x < 0) continue;
                int y = x - k;
                while (x < n && y < m && Objects.equals(source.get(startX + x), target.get(startY + y))) {
                    tick();
                    x++;
                    y++;
                }
                forward[center + k] = x;
                if (odd && overlaps(backward, depth - 1, delta - k, n - x)) {
                    return new Split(startX + x, startY + y, depth, depth - 1);
                }
            }
            if (2L * depth > budget) break;
            for (int k = -depth; k <= depth; k += 2) {
                tick();
                int x = advance(backward, depth, k, n, m);
                if (x < 0) continue;
                int y = x - k;
                while (x < n && y < m && Objects.equals(source.get(endX - x - 1), target.get(endY - y - 1))) {
                    tick();
                    x++;
                    y++;
                }
                backward[center + k] = x;
                if (!odd && overlaps(forward, depth, delta - k, n - x)) {
                    return new Split(endX - x, endY - y, depth, depth);
                }
            }
        }
        throw tooDistant();
    }

    // Only the previous depth's opposite-parity diagonals are read.
    private int advance(int[] frontier, int depth, int k, int n, int m) {
        if (depth == 0) return 0;
        int left = k > -depth ? frontier[center + k - 1] : -1;
        int right = k < depth ? frontier[center + k + 1] : -1;
        int x = left >= 0 && left < n ? left + 1 : -1;
        if (right > x && right - k <= m) x = right;
        frontier[center + k] = x;
        return x;
    }

    private boolean overlaps(int[] other, int depth, int k, int required) {
        return k >= -depth && k <= depth && other[center + k] >= required;
    }

    private void tick() {
        if ((++operations & 1023) == 0) checkTime();
    }

    private void checkTime() {
        if (System.nanoTime() - started >= timeoutNanos) {
            throw new DiffLimitExceededException("List comparison timed out");
        }
    }

    private static DiffLimitExceededException tooDistant() {
        return new DiffLimitExceededException("Maximum edit distance exceeded");
    }
}

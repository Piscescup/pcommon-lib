package io.github.piscescup.pcommon.text.match;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Optional;

import static java.util.Objects.requireNonNull;

/**
 * Case-sensitive edit distances and similarity scores over Unicode code points.
 * Surrogate pairs count as one character. Text is used as supplied, so callers
 * can choose their own normalization and case folding.
 *
 * <pre>{@code
 * StringSimilarity.levenshtein("kitten", "sitting");          // 3
 * StringSimilarity.levenshtein("kitten", "sitting", 2);       // -1
 * StringSimilarity.damerauLevenshtein("ca", "abc");         // 2
 * StringSimilarity.closestMatch("prot", List.of("port", "host"), 2);
 * }</pre>
 *
 * <p>All inputs must be non-null and stable during a call. The methods are
 * stateless and thread-safe. Distances use unit costs for each operation.
 *
 * @implNote The shorter sequence is indexed and the longer one is traversed
 * by code point. Working space is linear in the shorter code-point count.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class StringSimilarity {
    private StringSimilarity() {
    }

    /**
     * Computes the minimum number of insertions, deletions and substitutions.
     *
     * @param a the first sequence
     * @param b the second sequence
     * @return the exact Levenshtein distance
     */
    public static int levenshtein(CharSequence a, CharSequence b) {
        return levenshtein(a, b, Integer.MAX_VALUE);
    }

    /**
     * Computes a distance within a diagonal band. A length difference beyond
     * the limit, or a row whose best score exceeds the limit, ends the search.
     *
     * @param a           the first sequence
     * @param b           the second sequence
     * @param maxDistance the inclusive distance limit
     * @return the distance or {@code -1} when the limit is exceeded
     * @throws IllegalArgumentException if the limit is negative
     */
    public static int levenshtein(CharSequence a, CharSequence b, int maxDistance) {
        checkLimit(maxDistance);
        int m = length(a);
        int n = length(b);
        if (m < n) return levenshtein(b, a, maxDistance);
        if (m - n > maxDistance) return -1;
        if (n == 0) return m;
        int[] pattern = b.codePoints().toArray();
        int[] previous = new int[n + 1];
        int[] row = new int[n + 1];
        for (int j = 0; j <= n; j++) previous[j] = j;
        int offset = 0;
        for (int i = 1; i <= m; i++) {
            int cp = Character.codePointAt(a, offset);
            offset += Character.charCount(cp);
            int first = Math.max(1, i - maxDistance);
            int last = (int) Math.min(n, (long) i + maxDistance);
            row[0] = i;
            if (first > 1) row[first - 1] = Integer.MAX_VALUE;
            if (last < n) row[last + 1] = Integer.MAX_VALUE;
            int best = Integer.MAX_VALUE;
            for (int j = first; j <= last; j++) {
                int change = previous[j - 1] + (cp == pattern[j - 1] ? 0 : 1);
                int neighbor = Math.min(previous[j], row[j - 1]);
                row[j] = neighbor < change ? neighbor + 1 : change;
                best = Math.min(best, row[j]);
            }
            if (best > maxDistance) return -1;
            int[] swap = previous;
            previous = row;
            row = swap;
        }
        return previous[n] <= maxDistance ? previous[n] : -1;
    }

    /**
     * Computes the unrestricted Damerau-Levenshtein distance. An adjacent
     * transposition costs one edit. A character can participate in later
     * edits, including an insertion between two transposed characters.
     *
     * @param a the first sequence
     * @param b the second sequence
     * @return the minimum edit count including transpositions
     */
    public static int damerauLevenshtein(CharSequence a, CharSequence b) {
        int m = length(a);
        int n = length(b);
        if (m < n) return damerauLevenshtein(b, a);
        if (n == 0) return m;
        int[] pattern = b.codePoints().toArray();
        int[] previous = new int[n + 1];
        int[] older = new int[n + 1];
        int[] row = new int[n + 1];
        int[] lastRow = new int[n + 1];
        int[] beforeMatch = new int[n + 1];
        for (int j = 0; j <= n; j++) previous[j] = j;
        int offset = 0;
        for (int i = 1; i <= m; i++) {
            int cp = Character.codePointAt(a, offset);
            offset += Character.charCount(cp);
            int lastColumn = 0;
            row[0] = i;
            for (int j = 1; j <= n; j++) {
                if (cp == pattern[j - 1]) {
                    row[j] = previous[j - 1];
                    lastRow[j] = i;
                    lastColumn = j;
                    if (j > 1) beforeMatch[j] = previous[j - 2];
                } else {
                    int best = 1 + Math.min(previous[j - 1], Math.min(previous[j], row[j - 1]));
                    // For crossed matches at (k,j) and (i,l), a swap costs
                    // D[k-1,l-1] + (i-k) + (j-l) - 1. If both gaps exceed
                    // one, substitutions and insertions/deletions cost no more.
                    int k = lastRow[j];
                    if (k > 0 && lastColumn > 0) {
                        if (k == i - 1) best = Math.min(best, older[lastColumn - 1] + (j - lastColumn));
                        else if (lastColumn == j - 1) best = Math.min(best, beforeMatch[j] + (i - k));
                    }
                    row[j] = best;
                }
            }
            int[] swap = older;
            older = previous;
            previous = row;
            row = swap;
        }
        return previous[n];
    }

    /**
     * Scores the sequences using Jaro similarity with a Winkler prefix
     * boost of 0.1 per matching code point, up to four, for scores above 0.7.
     * Two empty sequences have score one.
     *
     * @param a the first sequence
     * @param b the second sequence
     * @return a score in the closed interval from zero to one
     */
    public static double jaroWinkler(CharSequence a, CharSequence b) {
        int m = length(a);
        int n = length(b);
        if (m < n) return jaroWinkler(b, a);
        if (n == 0) return m == 0 ? 1 : 0;
        int[] pattern = b.codePoints().toArray();
        var positions = new HashMap<Integer, ArrayDeque<Integer>>();
        for (int j = 0; j < n; j++) positions.computeIfAbsent(pattern[j], _ -> new ArrayDeque<>()).add(j);
        boolean[] matched = new boolean[n];
        int[] order = new int[n];
        int radius = Math.max(0, m / 2 - 1);
        int prefix = 0;
        int count = 0;
        int offset = 0;
        for (int i = 0; i < m; i++) {
            int cp = Character.codePointAt(a, offset);
            offset += Character.charCount(cp);
            if (i == prefix && i < Math.min(4, n) && cp == pattern[i]) prefix++;
            var candidates = positions.get(cp);
            if (candidates == null) continue;
            while (!candidates.isEmpty() && candidates.getFirst() < i - radius) candidates.removeFirst();
            if (!candidates.isEmpty() && candidates.getFirst() - i <= radius) {
                matched[candidates.removeFirst()] = true;
                order[count++] = cp;
            }
        }
        if (count == 0) return 0;
        int outOfOrder = 0;
        int next = 0;
        for (int j = 0; j < n; j++) {
            if (matched[j] && pattern[j] != order[next++]) outOfOrder++;
        }
        double matches = count;
        double score = (matches / m + matches / n + (matches - outOfOrder / 2.0) / matches) / 3.0;
        return score > 0.7 ? score + prefix * 0.1 * (1.0 - score) : score;
    }

    /**
     * Finds the first candidate with the smallest Levenshtein distance in
     * the supplied limit. The search stops at an exact match.
     *
     * @param input       the text to match
     * @param candidates  candidates in tie-breaking order
     * @param maxDistance the inclusive distance limit
     * @return the first closest match, or empty if none qualifies
     * @throws IllegalArgumentException if the limit is negative
     */
    public static Optional<String> closestMatch(String input, Iterable<String> candidates, int maxDistance) {
        requireNonNull(input, "input");
        checkLimit(maxDistance);
        String best = null;
        int limit = maxDistance;
        for (String candidate : candidates) {
            int distance = levenshtein(input, candidate, limit);
            if (distance == 0) return Optional.of(candidate);
            if (distance > 0) {
                best = candidate;
                limit = distance - 1;
            }
        }
        return Optional.ofNullable(best);
    }

    private static int length(CharSequence text) {
        return Character.codePointCount(text, 0, text.length());
    }

    private static void checkLimit(int limit) {
        if (limit < 0) throw new IllegalArgumentException("Negative distance limit");
    }
}

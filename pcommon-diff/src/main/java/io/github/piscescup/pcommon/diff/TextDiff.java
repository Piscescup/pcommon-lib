package io.github.piscescup.pcommon.diff;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Compares text by physical lines, retaining each LF and any preceding CR.
 * A final unterminated line is a separate element. An empty document has
 * zero lines and a trailing newline does not add an extra empty line.
 *
 * <pre>{@code
 * var diff = TextDiff.lines("a\nb\n", "a\nc\n");
 * String preview = UnifiedDiffFormatter.format(diff, "old", "new", 3);
 * }</pre>
 *
 * <p>Differences in terminators are intentional changes. Input is neither
 * trimmed nor normalized. All methods are stateless and thread-safe.
 *
 * @implNote Splitting takes one linear pass before the bounded
 * {@link ListDiff} search starts.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TextDiff {
    private TextDiff() {
    }

    /**
     * Compares text using the default {@link ListDiff} limits.
     *
     * @param before the original text
     * @param after  the replacement text
     * @return the shortest line edit script
     * @throws DiffLimitExceededException if a search limit is exceeded
     */
    public static ListDiff<String> lines(String before, String after) {
        return ListDiff.between(split(before), split(after));
    }

    /**
     * Compares text with explicit limits for the line comparison.
     *
     * @param before      the original text
     * @param after       the replacement text
     * @param maxDistance the inclusive number of inserted and deleted lines
     * @param timeout     the non-negative search timeout
     * @return the shortest line edit script
     * @throws IllegalArgumentException if either limit is negative
     * @throws DiffLimitExceededException if a search limit is exceeded
     */
    public static ListDiff<String> lines(String before, String after, int maxDistance, Duration timeout) {
        return ListDiff.between(split(before), split(after), maxDistance, timeout);
    }

    private static List<String> split(String text) {
        var lines = new ArrayList<String>();
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                lines.add(text.substring(start, i + 1));
                start = i + 1;
            }
        }
        if (start < text.length()) lines.add(text.substring(start));
        return lines;
    }
}

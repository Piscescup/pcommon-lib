package io.github.piscescup.pcommon.diff;

import java.util.Objects;

/**
 * Renders a {@link TextDiff#lines(String, String)} result in unified format.
 * Hunk headers use one-based line numbers and zero-length ranges start at
 * the preceding line. A missing final newline is marked explicitly.
 *
 * <pre>{@code
 * var diff = TextDiff.lines("one\n", "two\n");
 * String text = UnifiedDiffFormatter.format(diff, "a/file", "b/file", 3);
 * }</pre>
 *
 * <p>Unchanged documents produce the empty string. Labels are printed
 * literally and cannot contain CR or LF. This class is stateless.
 *
 * @implNote Headers and marker lines use LF, regardless of platform.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class UnifiedDiffFormatter {
    private UnifiedDiffFormatter() {
    }

    /**
     * Formats a script with labels {@code before} and {@code after} and up
     * to three context lines on each side.
     *
     * @param diff the line comparison
     * @return a unified diff, or an empty string for equal texts
     */
    public static String format(ListDiff<String> diff) {
        return format(diff, "before", "after", 3);
    }

    /**
     * Formats the supplied line edits. Values must retain their original
     * terminators as in {@link TextDiff#lines(String, String)}.
     *
     * @param diff         the line comparison
     * @param beforeName   the source label
     * @param afterName    the target label
     * @param contextLines the non-negative number of surrounding lines
     * @return a unified diff, or an empty string for equal texts
     * @throws IllegalArgumentException if a label spans lines or the context is negative
     */
    public static String format(ListDiff<String> diff, String beforeName, String afterName, int contextLines) {
        checkLabel(beforeName);
        checkLabel(afterName);
        var hunks = diff.hunks(contextLines);
        if (hunks.isEmpty()) return "";
        var out = new StringBuilder("--- ").append(beforeName).append("\n+++ ").append(afterName).append('\n');
        for (var hunk : hunks) {
            out.append("@@ -");
            range(out, hunk.beforeStart(), hunk.beforeCount());
            out.append(" +");
            range(out, hunk.afterStart(), hunk.afterCount());
            out.append(" @@\n");
            for (var edit : hunk.edits()) {
                char prefix = switch (edit.kind()) {
                    case KEEP -> ' ';
                    case INSERT -> '+';
                    case DELETE -> '-';
                };
                String line = Objects.requireNonNull(edit.value(), "line");
                out.append(prefix).append(line);
                if (!line.endsWith("\n")) out.append("\n\\ No newline at end of file\n");
            }
        }
        return out.toString();
    }

    private static void range(StringBuilder out, int start, int count) {
        out.append(count == 0 ? start : start + 1);
        if (count != 1) out.append(',').append(count);
    }

    private static void checkLabel(String label) {
        if (label.indexOf('\r') >= 0 || label.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("Multiline diff label");
        }
    }
}

package io.github.piscescup.pcommon.text.format;

import java.util.Objects;

/**
 * Formats positional placeholders. Each {@code {}} consumes the next argument.
 * An explicit zero-based index such as {@code {1}} leaves that cursor unchanged.
 * Escape an opening brace or backslash by preceding it with a backslash.
 *
 * <pre>{@code
 * StringFormatter.format("Hello, {}!", "Java");      // Hello, Java!
 * StringFormatter.format("{1}/{0}/{1}", "a", "b");   // b/a/b
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class StringFormatter {
    private StringFormatter() {}

    /**
     * Replaces positional placeholders in a single pass. Other braces and inserted
     * values are literal. Unused arguments are ignored and null values render as
     * {@code null}.
     *
     * @param pattern the format string
     * @param arguments the positional values
     * @return the rendered text
     * @throws IllegalArgumentException if a placeholder references a missing argument
     */
    public static String format(String pattern, Object... arguments) {
        Objects.requireNonNull(pattern, "pattern");
        Objects.requireNonNull(arguments, "arguments");
        StringBuilder result = new StringBuilder(pattern.length());
        int nextArgument = 0;
        for (int i = 0; i < pattern.length(); ) {
            char current = pattern.charAt(i++);
            if (current == '\\' && i < pattern.length()) {
                char next = pattern.charAt(i);
                if (next == '{' || next == '\\') {
                    result.append(next);
                    i++;
                    continue;
                }
            }
            if (current != '{') {
                result.append(current);
                continue;
            }

            int end = i;
            while (end < pattern.length() && pattern.charAt(end) >= '0' && pattern.charAt(end) <= '9') end++;
            if (end == pattern.length() || pattern.charAt(end) != '}') {
                result.append('{');
                continue;
            }
            int index = end == i ? nextArgument++ : Integer.parseInt(pattern, i, end, 10);
            if (index >= arguments.length) throw new IllegalArgumentException("Missing argument " + index);
            result.append(arguments[index]);
            i = end + 1;
        }
        return result.toString();
    }
}

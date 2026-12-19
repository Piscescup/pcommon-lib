package io.github.piscescup.pcommon.io.reader;

import static java.util.Objects.requireNonNull;

/**
 * An immutable representation of one physical line of text without its line
 * terminator.
 *
 * <p>Line numbers start at {@code 1}; non-positive numbers are rejected with
 * {@link IllegalArgumentException} and a {@code null} {@code content} is
 * rejected with {@link NullPointerException}. When produced by
 * {@link LineReader}, {@code number} retains the physical position in the input
 * even when blank lines are skipped.
 *
 * <p>Instances are immutable and thread-safe.
 *
 * <pre>{@code
 * try (var lines = LineReader.builder().skipBlankLines().open(path)) {
 *     lines.stream()
 *         .filter(line -> line.content().contains("ERROR"))
 *         .forEach(line -> System.out.println(line.number() + ": " + line.content()));
 * }
 * }</pre>
 *
 * @param number  the one-based line number, including skipped blank lines
 * @param content the original text before the terminator
 * @see LineReader
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record Line(long number, String content) {
    /**
     * Validates the line number and text.
     */
    public Line {
        if (number <= 0) throw new IllegalArgumentException("Line numbers start at one");
        requireNonNull(content, "content");
    }
}

package io.github.piscescup.pcommon.io.reader;

import static java.util.Objects.requireNonNull;

/**
 * One physical line of text without its terminator.
 *
 * @param number  the one-based line number, including skipped blank lines
 * @param content the original text before the terminator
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

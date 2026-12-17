package io.github.piscescup.pcommon.io.reader;

import io.github.piscescup.pcommon.io.exception.LineTooLongException;

/**
 * Incremental CR/LF parser shared by finite and growing inputs.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class LineParser {
    private final int limit;
    private final StringBuilder content = new StringBuilder();
    private long number;
    private boolean afterCarriageReturn;

    LineParser(int limit) {
        this(limit, false);
    }

    LineParser(int limit, boolean afterCarriageReturn) {
        if (limit < 0) throw new IllegalArgumentException("Negative line length");
        this.limit = limit;
        this.afterCarriageReturn = afterCarriageReturn;
    }

    Line accept(char value) throws LineTooLongException {
        if (afterCarriageReturn) {
            afterCarriageReturn = false;
            if (value == '\n') return null;
        }
        if (value == '\r' || value == '\n') {
            afterCarriageReturn = value == '\r';
            return complete();
        }
        if (content.length() == limit) throw new LineTooLongException(number + 1, limit);
        content.append(value);
        return null;
    }

    Line finish() {
        return content.isEmpty() ? null : complete();
    }

    private Line complete() {
        var line = new Line(++number, content.toString());
        content.setLength(0);
        return line;
    }
}

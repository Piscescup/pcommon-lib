package io.github.piscescup.pcommon.text.unicode;

import java.util.ArrayList;
import java.util.List;

import static io.github.piscescup.pcommon.text.unicode.UnicodeUtils.GRAPHEME;

/**
 * Estimates terminal columns using the JDK's {@code \X} extended grapheme
 * clusters. Common East Asian wide and fullwidth characters and emoji
 * presentations occupy two columns. Other visible clusters, including
 * ambiguous-width characters, occupy one. Combining marks, format characters
 * and controls have no independent width.
 *
 * <p>Actual rendering depends on the terminal and font. Supply plain text
 * with tabs expanded and any terminal escape sequences removed. Only
 * {@link #wrap} accepts line breaks.
 *
 * <pre>{@code
 * TextWidth.widthOf("中e\u0301👩‍💻"); // 5
 * TextWidth.padEnd("中", 4);          // "中  "
 * TextWidth.truncate("中国人", 3, "…"); // "中…"
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TextWidth {
    private TextWidth() {
    }

    /**
     * Measures one line of plain text.
     *
     * @param input the text to measure
     * @return the estimated number of display columns
     * @throws NullPointerException     if the input is null
     * @throws IllegalArgumentException if the input contains a line break
     * @throws ArithmeticException      if the width exceeds {@link Integer#MAX_VALUE}
     */
    public static int widthOf(CharSequence input) {
        return Math.toIntExact(measure(input.toString()));
    }

    /**
     * Adds spaces before the text until it reaches the requested width.
     *
     * @param input a single line of text
     * @param width the minimum number of columns, possibly zero
     * @return the padded text, or the original text if already wide enough
     * @throws NullPointerException     if the input is null
     * @throws IllegalArgumentException if the width is negative or the input contains a line break
     */
    public static String padStart(CharSequence input, int width) {
        String text = input.toString();
        return padding(text, width, true) + text;
    }

    /**
     * Adds spaces after the text until it reaches the requested width.
     *
     * @param input a single line of text
     * @param width the minimum number of columns, possibly zero
     * @return the padded text, or the original text if already wide enough
     * @throws NullPointerException     if the input is null
     * @throws IllegalArgumentException if the width is negative or the input contains a line break
     */
    public static String padEnd(CharSequence input, int width) {
        String text = input.toString();
        return text + padding(text, width, false);
    }

    private static String padding(String text, int width, boolean before) {
        if (width < 0) throw new IllegalArgumentException("Width must be non-negative");
        long used = measure(text);
        if (used >= width) return "";
        int spaces = width - (int) used;
        // Only the adjacent space can join a grapheme at the text boundary.
        if (used > 0 && text.charAt(before ? 0 : text.length() - 1) > 0x7F
            && measure(before ? " " + text : text + " ") == used) {
            spaces++;
        }
        return " ".repeat(spaces);
    }

    /**
     * Keeps a prefix of whole graphemes, reserving space for the marker only
     * when the input exceeds the limit. If the marker alone is too wide,
     * the result is the longest prefix of the marker that fits.
     *
     * @param input  a single line of text
     * @param width  the maximum number of columns, including the marker
     * @param marker the single-line suffix, or an empty string for a hard cut
     * @return text within the column limit
     * @throws NullPointerException     if the input or marker is null
     * @throws IllegalArgumentException if the width is negative or either string contains a line break
     */
    public static String truncate(CharSequence input, int width, String marker) {
        if (width < 0) throw new IllegalArgumentException("Width must be non-negative");
        String text = input.toString();
        long markerWidth = measure(marker);
        if (measure(text) <= width) return text;
        if (markerWidth >= width) return prefix(marker, width);
        int available = width - (int) markerWidth;
        String head = prefix(text, available);
        if (marker.isEmpty()) return head;
        String result = head + marker;
        // A leading variation selector or keycap can widen the last retained cluster.
        if (invisible(marker.codePointAt(0)) && measure(result) > width) {
            return markerWidth == 0 ? prefix(result, width) : prefix(text, available - 1) + marker;
        }
        return result;
    }

    /**
     * Wraps at grapheme boundaries, retaining whitespace and starting a new
     * line for each {@code \R} line break. CRLF counts as one break. The
     * separators are omitted, but empty lines and the final line are kept.
     * A grapheme wider than the limit occupies a line by itself.
     *
     * @param input the text to wrap
     * @param width the positive column limit per line
     * @return an unmodifiable list of lines, including one empty line for empty input
     * @throws NullPointerException     if the input is null
     * @throws IllegalArgumentException if the width is not positive
     */
    public static List<String> wrap(CharSequence input, int width) {
        if (width <= 0) throw new IllegalArgumentException("Width must be positive");
        String text = input.toString();
        var lines = new ArrayList<String>();
        var matcher = GRAPHEME.matcher(text);
        int start = 0;
        int used = 0;
        while (matcher.find()) {
            if (lineBreak(text.charAt(matcher.start()))) {
                lines.add(text.substring(start, matcher.start()));
                start = matcher.end();
                used = 0;
                continue;
            }
            int next = columns(text, matcher.start(), matcher.end());
            if (used > 0 && next > 0 && next > width - used) {
                lines.add(text.substring(start, matcher.start()));
                start = matcher.start();
                used = 0;
            }
            used += next;
        }
        lines.add(text.substring(start));
        return List.copyOf(lines);
    }

    private static long measure(String text) {
        var matcher = GRAPHEME.matcher(text);
        long width = 0;
        while (matcher.find()) {
            if (lineBreak(text.charAt(matcher.start()))) {
                throw new IllegalArgumentException("Expected a single line");
            }
            width += columns(text, matcher.start(), matcher.end());
        }
        return width;
    }

    private static String prefix(String text, int remaining) {
        var matcher = GRAPHEME.matcher(text);
        while (matcher.find()) {
            remaining -= columns(text, matcher.start(), matcher.end());
            if (remaining < 0) return text.substring(0, matcher.start());
        }
        return text;
    }

    private static boolean lineBreak(char c) {
        return (c >= '\n' && c <= '\r') || c == '\u0085' || c == '\u2028' || c == '\u2029';
    }

    private static int columns(String text, int start, int end) {
        char first = text.charAt(start);
        if (end == start + 1 && first >= ' ' && first < 0x7F) return 1;
        int width = 0;
        boolean emojiBase = false;
        boolean emoji = false;
        for (int i = start; i < end; ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == 0xFE0E) {
                emoji = false; // Text presentation.
            } else if (cp == 0xFE0F || cp == 0x20E3) {
                emoji |= emojiBase; // Emoji presentation or enclosing keycap.
            } else if (!invisible(cp)) {
                if (wide(cp)) return 2;
                // A joined pictographic sequence shares one pair of columns.
                if (emojiBase && Character.isExtendedPictographic(cp)) return 2;
                emojiBase = Character.isEmoji(cp);
                emoji |= Character.isEmojiPresentation(cp);
                width = 1;
            }
        }
        return emoji ? 2 : width;
    }

    private static boolean invisible(int cp) {
        return switch (Character.getType(cp)) {
            case Character.CONTROL, Character.FORMAT, Character.NON_SPACING_MARK,
                 Character.COMBINING_SPACING_MARK, Character.ENCLOSING_MARK -> true;
            default -> false;
        };
    }

    // Common wide ranges outside the JDK emoji properties. Halfwidth kana stay narrow.
    private static boolean wide(int cp) {
        return (cp >= 0x1100 && cp <= 0x115F) || cp == 0x2329 || cp == 0x232A
            || (cp >= 0x2E80 && cp <= 0xA4CF && cp != 0x303F) // CJK, kana, Yi
            || (cp >= 0xA960 && cp <= 0xA97C) || (cp >= 0xAC00 && cp <= 0xD7A3) // Hangul
            || (cp >= 0xF900 && cp <= 0xFAFF) // Compatibility ideographs
            || (cp >= 0xFE10 && cp <= 0xFE19) || (cp >= 0xFE30 && cp <= 0xFE6F)
            || (cp >= 0xFF01 && cp <= 0xFF60) || (cp >= 0xFFE0 && cp <= 0xFFE6)
            || (cp >= 0x16FE0 && cp <= 0x18DFF) // Ideographic symbols, Tangut, Khitan
            || (cp >= 0x1AFF0 && cp <= 0x1B2FF) // Supplementary kana
            || (cp >= 0x1F200 && cp <= 0x1F265) // Enclosed ideographic symbols
            || (cp >= 0x20000 && cp <= 0x3FFFD); // Supplementary CJK ideographs
    }
}

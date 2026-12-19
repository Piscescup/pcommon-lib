package io.github.piscescup.pcommon.text.escape;

import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntFunction;

/**
 * Escapes text for a particular output context. Built-in string escapers produce
 * the contents of a quoted string without adding surrounding quotes. Replacements
 * are written literally in one pass.
 *
 * <pre>{@code
 * Escaper.htmlText().escape("a < b"); // a &lt; b
 * Escaper.builder().addEscape('&', "and").build().escape("A&B"); // AandB
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface Escaper {
    /**
     * Escapes a string.
     *
     * @param input the non-null input
     * @return the escaped text
     */
    String escape(String input);

    /**
     * {@return an escaper for HTML text nodes that encodes ampersands and angle brackets}
     */
    static Escaper htmlText() {
        return input -> translate(input, cp -> htmlReplacement(cp, false));
    }

    /**
     * {@return an escaper for quoted HTML attribute text that also encodes both quote characters}
     */
    static Escaper htmlAttribute() {
        return input -> translate(input, cp -> htmlReplacement(cp, true));
    }

    /**
     * Escapes XML 1.0 character data, including carriage returns that an XML
     * parser would otherwise normalize. Invalid XML characters are rejected.
     *
     * @return an escaper for text outside tags and CDATA sections
     * @since 1.0.0
     */
    static Escaper xmlText() {
        return input -> translate(input, cp -> xmlReplacement(cp, false));
    }

    /**
     * Escapes XML 1.0 attribute values, including both quotes and whitespace
     * subject to normalization. Invalid XML characters are rejected.
     *
     * @return an escaper for the inside of a quoted attribute
     * @since 1.0.0
     */
    static Escaper xmlAttribute() {
        return input -> translate(input, cp -> xmlReplacement(cp, true));
    }

    /**
     * Quotes an RFC 4180 field containing commas, double quotes, CR or LF.
     * Embedded quotes are doubled. No delimiter or line ending is appended.
     *
     * @return a CSV field escaper
     * @since 1.0.0
     */
    static Escaper csvField() {
        return input -> {
            for (int i = 0; i < input.length(); i++) {
                switch (input.charAt(i)) {
                    case ',', '"', '\r', '\n' -> {
                        return "\"" + input.replace("\"", "\"\"") + "\"";
                    }
                }
            }
            return input;
        };
    }

    /**
     * Encodes hyphens, angle brackets and ampersands in HTML comment text
     * so the input cannot form a comment delimiter. HTML parsers leave these
     * character references literal inside comments.
     *
     * @return an escaper for the contents of an HTML comment
     * @since 1.0.0
     */
    static Escaper htmlComment() {
        return input -> translate(input, cp -> cp == '-' ? "&#45;" : htmlReplacement(cp, false));
    }

    /**
     * {@return an escaper for the contents of a double-quoted Java string literal}
     */
    static Escaper javaString() {
        return input -> translate(input, cp -> stringReplacement(cp, true));
    }

    /**
     * {@return an escaper for the contents of a JSON string}
     */
    static Escaper jsonString() {
        return input -> translate(input, cp -> stringReplacement(cp, false));
    }

    /**
     * {@return a new builder for custom code point replacements}
     */
    static Builder builder() {
        return new Builder();
    }

    private static String htmlReplacement(int cp, boolean attribute) {
        return switch (cp) {
            case '&' -> "&amp;";
            case '<' -> "&lt;";
            case '>' -> "&gt;";
            case '"' -> attribute ? "&quot;" : null;
            case '\'' -> attribute ? "&#39;" : null;
            default -> null;
        };
    }

    private static String xmlReplacement(int cp, boolean attribute) {
        return switch (cp) {
            case '\r' -> "&#13;";
            case '\n' -> attribute ? "&#10;" : null;
            case '\t' -> attribute ? "&#9;" : null;
            case '\'' -> attribute ? "&apos;" : null;
            default -> {
                if (cp < 0x20 || (cp >= 0xd800 && cp <= 0xdfff) || cp == 0xfffe || cp == 0xffff) {
                    throw new IllegalArgumentException("Invalid XML 1.0 character U+" + Integer.toHexString(cp));
                }
                yield htmlReplacement(cp, attribute);
            }
        };
    }

    private static String stringReplacement(int cp, boolean javaLiteral) {
        return switch (cp) {
            case '"' -> "\\\"";
            case '\\' -> "\\\\";
            case '\b' -> "\\b";
            case '\f' -> "\\f";
            case '\n' -> "\\n";
            case '\r' -> "\\r";
            case '\t' -> "\\t";
            default -> {
                boolean unpaired = cp >= Character.MIN_SURROGATE && cp <= Character.MAX_SURROGATE;
                if (cp < 0x20 || unpaired || (javaLiteral && Character.isISOControl(cp))) {
                    yield "\\u" + HexFormat.of().toHexDigits((char) cp);
                }
                yield null;
            }
        };
    }

    private static String translate(String input, IntFunction<String> replacement) {
        StringBuilder result = null;
        int start = 0;
        for (int i = 0; i < input.length(); ) {
            int cp = input.codePointAt(i);
            int next = i + Character.charCount(cp);
            String escaped = replacement.apply(cp);
            if (escaped != null) {
                if (result == null) result = new StringBuilder(input.length());
                result.append(input, start, i).append(escaped);
                start = next;
            }
            i = next;
        }
        return result == null ? input : result.append(input, start, input.length()).toString();
    }

    /**
     * Collects custom escapes. Building an escaper takes an independent snapshot.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    final class Builder {
        private final Map<Integer, String> replacements = new HashMap<>();

        private Builder() {
        }

        /**
         * Sets or replaces the rule for one code point.
         *
         * @param codePoint   the original code point
         * @param replacement the literal replacement, possibly empty to remove matches
         * @return this builder
         * @throws IllegalArgumentException if the code point is invalid
         */
        public Builder addEscape(int codePoint, String replacement) {
            if (!Character.isValidCodePoint(codePoint)) {
                throw new IllegalArgumentException("Invalid code point " + codePoint);
            }
            replacements.put(codePoint, Objects.requireNonNull(replacement, "replacement"));
            return this;
        }

        /**
         * {@return an immutable escaper using the current rules}
         */
        public Escaper build() {
            Map<Integer, String> snapshot = Map.copyOf(replacements);
            return input -> translate(input, snapshot::get);
        }
    }
}

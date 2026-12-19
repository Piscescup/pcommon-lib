package io.github.piscescup.pcommon.text.escape;

import java.util.Objects;

/**
 * Decodes character references and string escapes in a single pass.
 *
 * <p>The input is a string's contents, without surrounding quotes. Decoded
 * characters are appended literally. Unescaped text passes through unchanged.
 * For example, a decoded ampersand never starts a second HTML reference.
 *
 * <pre>{@code
 * Unescaper.html().unescape("&amp;lt;");       // "&lt;"
 * Unescaper.jsonString().unescape("a\\nb");    // "a\nb"
 * Unescaper.javaString(Unescaper.Policy.PRESERVE).unescape("\\q"); // "\\q"
 * }</pre>
 *
 * <p>Factories return thread-safe decoders. The default {@link Policy#STRICT}
 * reports the UTF-16 index of the first malformed escape. All arguments must
 * be non-null. These decoders do not validate a complete JSON or HTML document.
 *
 * @implNote Unicode string escapes represent individual UTF-16 code units,
 * preserving even isolated surrogates emitted by {@link Escaper#jsonString()}.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface Unescaper {
    /**
     * Controls how malformed escape sequences are handled.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    enum Policy {
        /**
         * Stop at the first invalid escape and report its position.
         */
        STRICT,
        /**
         * Copy the invalid introducer and continue scanning the original input.
         */
        PRESERVE
    }

    /**
     * Decodes the supplied text.
     *
     * @param input the escaped contents
     * @return the decoded text
     * @throws IllegalArgumentException for an invalid escape in strict mode
     */
    String unescape(String input);

    /**
     * Creates a strict HTML reference decoder.
     *
     * @return the decoder described by {@link #html(Policy)}
     */
    static Unescaper html() {
        return html(Policy.STRICT);
    }

    /**
     * Decodes semicolon-terminated decimal and hexadecimal scalar references
     * and the names {@code amp}, {@code lt}, {@code gt}, {@code quot},
     * {@code apos} and {@code nbsp}. Zero, surrogates and code points above
     * {@link Character#MAX_CODE_POINT} are invalid.
     *
     * @param policy how to handle malformed or unknown references
     * @return an HTML reference decoder
     */
    static Unescaper html(Policy policy) {
        Objects.requireNonNull(policy, "policy");
        return input -> decode(input, policy, '&', false);
    }

    /**
     * Creates a strict Java escape decoder.
     *
     * @return the decoder described by {@link #javaString(Policy)}
     */
    static Unescaper javaString() {
        return javaString(Policy.STRICT);
    }

    /**
     * Decodes Java string escapes, including octal escapes, escaped single
     * quotes, escaped spaces and four-digit Unicode escapes with one or more
     * {@code u} markers. No preprocessing of Java source code is performed.
     *
     * @param policy how to handle malformed escapes
     * @return a Java string decoder
     */
    static Unescaper javaString(Policy policy) {
        Objects.requireNonNull(policy, "policy");
        return input -> decode(input, policy, '\\', true);
    }

    /**
     * Creates a strict JSON escape decoder.
     *
     * @return the decoder described by {@link #jsonString(Policy)}
     */
    static Unescaper jsonString() {
        return jsonString(Policy.STRICT);
    }

    /**
     * Decodes the JSON backslash escapes, including escaped slashes and
     * Unicode escapes with exactly four ASCII hexadecimal digits.
     *
     * @param policy how to handle malformed escapes
     * @return a JSON string decoder
     */
    static Unescaper jsonString(Policy policy) {
        Objects.requireNonNull(policy, "policy");
        return input -> decode(input, policy, '\\', false);
    }

    private static String decode(String input, Policy policy, char marker, boolean javaLiteral) {
        int index = input.indexOf(marker);
        if (index < 0) return input;
        var result = new StringBuilder(input.length());
        int start = 0;
        while (index >= 0) {
            result.append(input, start, index);
            start = marker == '&' ? reference(input, index + 1, result)
                : escape(input, index + 1, result, javaLiteral);
            if (start < 0) {
                if (policy == Policy.STRICT) throw new IllegalArgumentException("Invalid escape at index " + index);
                result.append(marker);
                start = index + 1;
            }
            index = input.indexOf(marker, start);
        }
        return result.append(input, start, input.length()).toString();
    }

    private static int reference(String input, int i, StringBuilder result) {
        if (i == input.length()) return -1;
        if (input.charAt(i) != '#') {
            int end = i;
            while (end < input.length() && end - i <= 4 && input.charAt(end) != ';') end++;
            if (end == input.length() || input.charAt(end) != ';') return -1;
            int cp = switch (input.substring(i, end)) {
                case "amp" -> '&';
                case "lt" -> '<';
                case "gt" -> '>';
                case "quot" -> '"';
                case "apos" -> '\'';
                case "nbsp" -> 0xa0;
                default -> -1;
            };
            if (cp < 0) return -1;
            result.appendCodePoint(cp);
            return end + 1;
        }

        i++;
        int radix = 10;
        if (input.startsWith("x", i) || input.startsWith("X", i)) {
            radix = 16;
            i++;
        }
        int cp = 0;
        for (; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == ';') {
                if (cp == 0 || (cp >= 0xd800 && cp <= 0xdfff)) return -1;
                result.appendCodePoint(cp);
                return i + 1;
            }
            int digit = asciiDigit(c, radix);
            if (digit < 0) return -1;
            cp = cp * radix + digit;
            if (cp > Character.MAX_CODE_POINT) return -1;
        }
        return -1;
    }

    private static int escape(String input, int i, StringBuilder result, boolean javaLiteral) {
        if (i == input.length()) return -1;
        char c = input.charAt(i++);
        int value;
        switch (c) {
            case '"', '\\' -> value = c;
            case 'b' -> value = '\b';
            case 'f' -> value = '\f';
            case 'n' -> value = '\n';
            case 'r' -> value = '\r';
            case 't' -> value = '\t';
            case '/' -> value = javaLiteral ? -1 : c;
            case '\'' -> value = javaLiteral ? c : -1;
            case 's' -> value = javaLiteral ? ' ' : -1;
            case 'u' -> {
                if (javaLiteral) {
                    while (input.startsWith("u", i)) i++;
                }
                if (input.length() - i < 4) return -1;
                value = 0;
                for (int j = 0; j < 4; j++) {
                    int digit = asciiDigit(input.charAt(i++), 16);
                    if (digit < 0) return -1;
                    value = value * 16 + digit;
                }
            }
            default -> {
                if (!javaLiteral || c < '0' || c > '7') return -1;
                value = c - '0';
                int remaining = c <= '3' ? 2 : 1;
                while (remaining-- > 0 && i < input.length()) {
                    int digit = asciiDigit(input.charAt(i), 8);
                    if (digit < 0) break;
                    value = value * 8 + digit;
                    i++;
                }
            }
        }
        if (value < 0) return -1;
        result.append((char) value);
        return i;
    }

    private static int asciiDigit(char c, int radix) {
        return c < 128 ? Character.digit(c, radix) : -1;
    }
}

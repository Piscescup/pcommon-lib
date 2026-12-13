package io.github.piscescup.pcommon.text.naming;

import java.util.Locale;
import java.util.Objects;

/**
 * Target format for an identifier or a sequence of words.
 *
 * <p>Whitespace, underscores and hyphens separate words. A capital letter starts
 * a new word after a lowercase letter or digit, or at the end of an acronym
 * when followed by a lowercase letter. Each word uses the target format's
 * casing, independent of the default locale.</p>
 *
 * <pre>{@code
 * CaseFormat.LOWER_SNAKE.convert("XMLHttpRequest");  // xml_http_request
 * CaseFormat.UPPER_CAMEL.convert("XML_file");        // XmlFile
 * CaseFormat.LOWER_CAMEL.convert("STATIC_FINAL");    // staticFinal
 * CaseFormat.UPPER_KEBAB.convert("v2Server");        // V2-SERVER
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum CaseFormat {
    /**
     * {@code httpServer}
     */
    LOWER_CAMEL(""),
    /**
     * {@code HttpServer}
     */
    UPPER_CAMEL(""),

    /**
     * {@code http_server}
     */
    LOWER_SNAKE("_"),
    /**
     * {@code HTTP_SERVER}
     */
    UPPER_SNAKE("_"),
    /**
     * {@code Http_Server}
     */
    TITLE_SNAKE("_"),

    /**
     * {@code http-server}
     */
    LOWER_KEBAB("-"),
    /**
     * {@code HTTP-SERVER}
     */
    UPPER_KEBAB("-"),
    /**
     * {@code Http-Server}
     */
    TITLE_KEBAB("-"),

    /**
     * {@code http server}
     */
    LOWER_SPACE(" "),

    /**
     * {@code HTTP SERVER}
     */
    UPPER_SPACE(" "),

    /**
     * {@code Http Server}
     */
    TITLE_SPACE(" ");

    private final String separator;

    CaseFormat(String separator) {
        this.separator = separator;
    }

    /**
     * Converts a name to this format, accepting mixed input conventions.
     *
     * @param input the name to convert
     * @return the converted name, or an empty string if there are no words
     * @throws NullPointerException if {@code input} is {@code null}
     */
    public String convert(String input) {
        return convert(input, separator);
    }

    /**
     * Applies this format's word casing with a literal output separator.
     * For example, {@code UPPER_SNAKE.convert("userId", "::")} returns {@code USER::ID}.
     *
     * @param input     the name to convert
     * @param separator text inserted between words, which may be empty
     * @return the converted name, or an empty string if there are no words
     * @throws NullPointerException if either argument is {@code null}
     */
    public String convert(String input, String separator) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(separator, "separator");

        StringBuilder result = new StringBuilder(input.length());
        int start = 0;
        for (int i = 0; i < input.length(); ) {
            int current = input.codePointAt(i);
            int next = i + Character.charCount(current);
            if (current == '_' || current == '-' || Character.isWhitespace(current)) {
                appendWord(result, input.substring(start, i), separator);
                start = next;
            } else if (i > start && Character.isUpperCase(current) && startsWord(input, i, next)) {
                appendWord(result, input.substring(start, i), separator);
                start = i;
            }
            i = next;
        }
        appendWord(result, input.substring(start), separator);
        return result.toString();
    }

    private static boolean startsWord(String input, int index, int next) {
        int previous = input.codePointBefore(index);
        if (Character.isLowerCase(previous) || Character.isDigit(previous)) return true;

        // Split XML|File before the F, keeping the acronym together.
        return Character.isUpperCase(previous) && next < input.length()
            && Character.isLowerCase(input.codePointAt(next));
    }

    private void appendWord(StringBuilder result, String word, String separator) {
        if (word.isEmpty()) return;
        boolean first = result.isEmpty();
        if (!first) result.append(separator);
        result.append(switch (this) {
            case LOWER_CAMEL -> first ? word.toLowerCase(Locale.ROOT) : titleCase(word);
            case UPPER_CAMEL, TITLE_SNAKE, TITLE_KEBAB, TITLE_SPACE -> titleCase(word);
            case LOWER_SNAKE, LOWER_KEBAB, LOWER_SPACE -> word.toLowerCase(Locale.ROOT);
            case UPPER_SNAKE, UPPER_KEBAB, UPPER_SPACE -> word.toUpperCase(Locale.ROOT);
        });
    }

    private static String titleCase(String word) {
        int end = Character.charCount(word.codePointAt(0));
        return word.substring(0, end).toUpperCase(Locale.ROOT) + word.substring(end).toLowerCase(Locale.ROOT);
    }
}

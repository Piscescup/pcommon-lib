package io.github.piscescup.pcommon.util;

import org.jetbrains.annotations.NotNull;

/**
 * Utility class for {@link String} operations.
 * <p>
 * This class provides null-safe utility methods for common
 * {@link String} checks and transformations.
 * </p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class StringUtils {

    private StringUtils() {}

    /**
     * An empty string constant: {@code ""}.
     */
    public static final String EMPTY_STRING = "";

    /**
     * A single space string constant: {@code " "}.
     */
    public static final String SPACE_STRING = " ";

    /**
     * A single space string constant: {@code "_"}.
     */
    public static final String UNDERLINE = "_";

    /**
     * A single space string constant: {@code "-"}.
     */
    public static final String HYPHEN = "-";

    /**
     * A single space string constant: {@code "..."}.
     */
    public static final String ELLIPSIS_3 = "...";

    /**
     * A single space string constant: {@code "... ..."}.
     */
    public static final String ELLIPSIS_6 = "... ...";


    /**
     * Checks whether the given string is {@code null}.
     *
     * @param string the string to check
     * @return {@code true} if the string is {@code null}, {@code false} otherwise
     */
    public static boolean isNull(final String string) {
        return string == null;
    }

    /**
     * Checks whether the given string is not {@code null}.
     *
     * @param string the string to check
     * @return {@code true} if the string is not {@code null}, {@code false} otherwise
     */
    public static boolean isNotNull(final String string) {
        return string != null;
    }

    /**
     * Checks whether the given string is {@code null} or empty.
     *
     * <p>
     * A string is considered empty if it is {@code null} or has
     * a length of {@code 0}.
     * </p>
     *
     * @param string the string to check
     * @return {@code true} if the string is {@code null} or empty,
     *         {@code false} otherwise
     */
    public static boolean isEmpty(final String string) {
        return string == null || string.isEmpty();
    }

    /**
     * Checks whether the given string is not {@code null} and not empty.
     *
     * @param string the string to check
     * @return {@code true} if the string is not empty,
     *         {@code false} otherwise
     */
    public static boolean isNotEmpty(final String string) {
        return !isEmpty(string);
    }

    /**
     * Checks whether the given string is blank.
     * <p>
     * A character is a Java
     * whitespace character if and only if it satisfies one of the
     * following criteria:
     * <ul>
     * <li> It is a Unicode space character ({@code SPACE_SEPARATOR},
     *      {@code LINE_SEPARATOR}, or {@code PARAGRAPH_SEPARATOR})
     *      but is not also a non-breaking space ({@code '\u005Cu00A0'},
     *      {@code '\u005Cu2007'}, {@code '\u005Cu202F'}).
     * <li> It is {@code '\u005Ct'}, U+0009 HORIZONTAL TABULATION.
     * <li> It is {@code '\u005Cn'}, U+000A LINE FEED.
     * <li> It is {@code '\u005Cu000B'}, U+000B VERTICAL TABULATION.
     * <li> It is {@code '\u005Cf'}, U+000C FORM FEED.
     * <li> It is {@code '\u005Cr'}, U+000D CARRIAGE RETURN.
     * <li> It is {@code '\u005Cu001C'}, U+001C FILE SEPARATOR.
     * <li> It is {@code '\u005Cu001D'}, U+001D GROUP SEPARATOR.
     * <li> It is {@code '\u005Cu001E'}, U+001E RECORD SEPARATOR.
     * <li> It is {@code '\u005Cu001F'}, U+001F UNIT SEPARATOR.
     * </ul>
     *
     * <p>
     * A string is considered blank if it is {@code null}, empty,
     * or contains only whitespace characters.
     * </p>
     *
     * @param string the string to check
     * @return {@code true} if the string is blank,
     *         {@code false} otherwise
     */
    public static boolean isBlank(final String string) {
        if (string == null) return true;
        int length = string.length();
        if (length == 0) return true;
        for (int i = 0; i < length; i++) {
            if (!Character.isWhitespace(string.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks whether the given string is not blank.
     *
     * @param string the string to check
     * @return {@code true} if the string is not blank,
     *         {@code false} otherwise
     */
    public static boolean isNotBlank(final String string) {
        return !isBlank(string);
    }

    /**
     * Trims leading and trailing whitespace from the given string.
     *
     * @param string the string to trim
     * @return the trimmed string, or {@code null} if the input string is {@code null}
     */
    public static String trim(final String string) {
        return string == null ? null : string.trim();
    }

    /**
     * Trims the given string or returns the specified default value
     * if the string is {@code null}.
     *
     * @param string the string to trim
     * @param defaultValue the value to return if the string is {@code null}
     * @return the trimmed string, or the default value if the string is {@code null}
     */
    public static String trimOrDefault(final String string, final String defaultValue) {
        return string == null ? defaultValue : string.trim();
    }

    /**
     * Trims the given string or returns an empty string
     * if the string is {@code null}.
     *
     * @param string the string to trim
     * @return the trimmed string, or an empty string if the string is {@code null}
     */
    public static String trimOrEmpty(final String string) {
        return trimOrDefault(string, EMPTY_STRING);
    }

    /**
     * Returns the length of the given string.
     *
     * <p>
     * If the string is {@code null}, this method returns {@code 0}.
     * </p>
     *
     * @param string the string to check
     * @return the length of the string, or {@code 0} if the string is {@code null}
     */
    public static int length(final String string) {
        return string == null ? 0 : string.length();
    }

    /**
     * Determines whether the given string is composed entirely of
     * uppercase letters.
     *
     * <p>
     * A string is considered {@code all upper case} if and only if:
     * </p>
     * <ul>
     *   <li>It contains <strong>at least one letter</strong>, and</li>
     *   <li>All letter characters in the string are uppercase
     *       according to {@link Character#isUpperCase(char)}</li>
     * </ul>
     *
     * <p>
     * Non-letter characters (such as digits, underscores, hyphens,
     * and other symbols) are ignored when determining the result.
     * </p>
     *
     * <pre>{@code
     * StringUtils.isAllUpper("XML");        // true
     * StringUtils.isAllUpper("HTTP2");      // true
     * StringUtils.isAllUpper("XML_FILE");   // true
     *
     * StringUtils.isAllUpper("Xml");        // false
     * StringUtils.isAllUpper("xml");        // false
     * StringUtils.isAllUpper("123");        // false
     * StringUtils.isAllUpper("");           // false
     * }</pre>
     *
     *
     * @param s the input string to check
     * @return {@code true} if the string contains at least one letter and
     *         all letter characters are uppercase; {@code false} otherwise
     * @throws NullPointerException if {@code s} is {@code null}
     */
    public static boolean isAllUpper(@NotNull String s) {
        if (isEmpty(s)) return false;

        boolean hasLetter = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
                if (!Character.isUpperCase(c)) return false;
            }
        }

        return hasLetter;
    }
}


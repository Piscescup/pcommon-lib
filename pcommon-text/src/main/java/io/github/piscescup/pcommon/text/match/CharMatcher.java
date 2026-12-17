package io.github.piscescup.pcommon.text.match;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.IntPredicate;

/**
 * A predicate on Unicode code points. Search results are UTF-16 offsets suitable
 * for {@link String#substring(int)}. Counts and replacements use whole code points.
 *
 * <pre>{@code
 * CharMatcher identifier = CharMatcher.letterOrDigit().or(CharMatcher.is('_'));
 * identifier.retainFrom("a-b_2"); // ab_2
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface CharMatcher extends IntPredicate {
    /**
     * {@return a matcher accepting every code point}
     */
    static CharMatcher any() {
        return cp -> true;
    }

    /**
     * {@return a matcher accepting no code points}
     */
    static CharMatcher none() {
        return cp -> false;
    }

    /**
     * {@return a matcher for Unicode decimal digits}
     */
    static CharMatcher digit() {
        return Character::isDigit;
    }

    /**
     * {@return a matcher for ASCII digits from 0 through 9}
     */
    static CharMatcher asciiDigit() {
        return inRange('0', '9');
    }

    /**
     * {@return a matcher for Unicode letters}
     */
    static CharMatcher letter() {
        return Character::isLetter;
    }

    /**
     * {@return a matcher for Unicode letters and digits}
     */
    static CharMatcher letterOrDigit() {
        return Character::isLetterOrDigit;
    }

    /**
     * {@return a matcher for uppercase code points}
     */
    static CharMatcher upperCase() {
        return Character::isUpperCase;
    }

    /**
     * {@return a matcher for lowercase code points}
     */
    static CharMatcher lowerCase() {
        return Character::isLowerCase;
    }

    /**
     * {@return a matcher following {@link Character#isWhitespace(int)}}
     */
    static CharMatcher whitespace() {
        return Character::isWhitespace;
    }

    /**
     * {@return a matcher for the 128 ASCII code points}
     */
    static CharMatcher ascii() {
        return inRange(0, 127);
    }

    /**
     * Matches one code point.
     *
     * @param codePoint a valid Unicode code point
     * @return the matching predicate
     */
    static CharMatcher is(int codePoint) {
        checkCodePoint(codePoint);
        return cp -> cp == codePoint;
    }

    /**
     * Excludes one code point.
     *
     * @param codePoint a valid Unicode code point
     * @return a matcher accepting every other code point
     */
    static CharMatcher isNot(int codePoint) {
        return is(codePoint).negate();
    }

    /**
     * Captures a snapshot of the supplied code points.
     *
     * @param characters the allowed characters
     * @return a matcher accepting any code point in the snapshot
     */
    static CharMatcher anyOf(CharSequence characters) {
        int[] allowed = characters.codePoints().sorted().distinct().toArray();
        return cp -> Arrays.binarySearch(allowed, cp) >= 0;
    }

    /**
     * Excludes all supplied code points.
     *
     * @param characters the excluded characters
     * @return a matcher accepting every other code point
     */
    static CharMatcher noneOf(CharSequence characters) {
        return anyOf(characters).negate();
    }

    /**
     * Matches a closed interval of code points.
     *
     * @param first the lower endpoint
     * @param last  the upper endpoint
     * @return the range matcher
     * @throws IllegalArgumentException if an endpoint is invalid or the range is reversed
     */
    static CharMatcher inRange(int first, int last) {
        checkCodePoint(first);
        checkCodePoint(last);
        if (first > last) throw new IllegalArgumentException("Reversed code point range");
        return cp -> first <= cp && cp <= last;
    }

    private static void checkCodePoint(int cp) {
        if (!Character.isValidCodePoint(cp)) throw new IllegalArgumentException("Invalid code point " + cp);
    }

    /**
     * Tests one code point.
     *
     * @param codePoint the code point to check
     * @return whether it matches
     */
    default boolean matches(int codePoint) {
        return test(codePoint);
    }

    @Override
    default CharMatcher and(IntPredicate other) {
        Objects.requireNonNull(other, "other");
        return cp -> test(cp) && other.test(cp);
    }

    @Override
    default CharMatcher or(IntPredicate other) {
        Objects.requireNonNull(other, "other");
        return cp -> test(cp) || other.test(cp);
    }

    @Override
    default CharMatcher negate() {
        return cp -> !test(cp);
    }

    /**
     * Tests every code point.
     *
     * @param input the text
     * @return true for empty input or if all code points match
     */
    default boolean matchesAllOf(CharSequence input) {
        return input.codePoints().allMatch(this);
    }

    /**
     * Searches for any match.
     *
     * @param input the text
     * @return whether at least one code point matches
     */
    default boolean matchesAnyOf(CharSequence input) {
        return indexIn(input) >= 0;
    }

    /**
     * Checks for the absence of matches.
     *
     * @param input the text
     * @return whether no code point matches
     */
    default boolean matchesNoneOf(CharSequence input) {
        return indexIn(input) < 0;
    }

    /**
     * Finds the first match.
     *
     * @param input the text
     * @return the UTF-16 offset, or -1 if absent
     */
    default int indexIn(CharSequence input) {
        for (int i = 0; i < input.length(); ) {
            int cp = Character.codePointAt(input, i);
            if (test(cp)) return i;
            i += Character.charCount(cp);
        }
        return -1;
    }

    /**
     * Finds the last match.
     *
     * @param input the text
     * @return the UTF-16 offset, or -1 if absent
     */
    default int lastIndexIn(CharSequence input) {
        for (int i = input.length(); i > 0; ) {
            int cp = Character.codePointBefore(input, i);
            i -= Character.charCount(cp);
            if (test(cp)) return i;
        }
        return -1;
    }

    /**
     * Counts matches.
     *
     * @param input the text
     * @return the number of matching code points
     */
    default int countIn(CharSequence input) {
        return (int) input.codePoints().filter(this).count();
    }

    /**
     * Removes matching code points.
     *
     * @param input the text
     * @return the remaining text
     */
    default String removeFrom(CharSequence input) {
        return negate().retainFrom(input);
    }

    /**
     * Keeps matching code points in input order.
     *
     * @param input the text
     * @return the retained text
     */
    default String retainFrom(CharSequence input) {
        StringBuilder result = new StringBuilder(input.length());
        input.codePoints().filter(this).forEachOrdered(result::appendCodePoint);
        return result.toString();
    }

    /**
     * Removes matches from both ends.
     *
     * @param input the text
     * @return the trimmed text
     */
    default String trimFrom(CharSequence input) {
        int start = 0;
        int end = input.length();
        while (start < end) {
            int cp = Character.codePointAt(input, start);
            if (!test(cp)) break;
            start += Character.charCount(cp);
        }
        while (end > start) {
            int cp = Character.codePointBefore(input, end);
            if (!test(cp)) break;
            end -= Character.charCount(cp);
        }
        return input.subSequence(start, end).toString();
    }

    /**
     * Replaces each match.
     *
     * @param input       the text
     * @param replacement the new code point
     * @return the transformed text
     */
    default String replaceFrom(CharSequence input, int replacement) {
        return replace(input, replacement, false);
    }

    /**
     * Replaces each contiguous run of matches with one code point.
     *
     * @param input       the text
     * @param replacement the new code point
     * @return the transformed text
     */
    default String collapseFrom(CharSequence input, int replacement) {
        return replace(input, replacement, true);
    }

    private String replace(CharSequence input, int replacement, boolean collapse) {
        checkCodePoint(replacement);
        StringBuilder result = new StringBuilder(input.length());
        boolean previousMatch = false;
        for (int i = 0; i < input.length(); ) {
            int cp = Character.codePointAt(input, i);
            boolean match = test(cp);
            if (!match || !collapse || !previousMatch) result.appendCodePoint(match ? replacement : cp);
            previousMatch = match;
            i += Character.charCount(cp);
        }
        return result.toString();
    }
}

package io.github.piscescup.pcommon.text.match;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Case-sensitive wildcard matching over the entire input. A question mark matches
 * one Unicode code point and an asterisk matches any number, including zero.
 * Both also match line breaks and path separators. A backslash quotes an asterisk,
 * question mark or backslash and is literal otherwise.
 *
 * <pre>{@code
 * var javaFile = WildcardMatcher.compile("*.java");
 * javaFile.matches("Main.java"); // true
 * files.stream().filter(javaFile).toList();
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class WildcardMatcher implements Predicate<String> {
    private static final int STAR = -1;
    private static final int SINGLE = -2;

    private final int[] tokens;

    private WildcardMatcher(int[] tokens) {
        this.tokens = tokens;
    }

    /**
     * Parses the pattern once for repeated matching.
     *
     * @param pattern the wildcard expression
     * @return an immutable matcher
     */
    public static WildcardMatcher compile(String pattern) {
        int[] tokens = new int[pattern.length()];
        int size = 0;
        for (int i = 0; i < pattern.length(); ) {
            int cp = pattern.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == '\\' && i < pattern.length()) {
                int next = pattern.codePointAt(i);
                if (next == '*' || next == '?' || next == '\\') {
                    cp = next;
                    i++;
                }
            } else if (cp == '*') {
                if (size > 0 && tokens[size - 1] == STAR) continue;
                cp = STAR;
            } else if (cp == '?') {
                cp = SINGLE;
            }
            tokens[size++] = cp;
        }
        return new WildcardMatcher(Arrays.copyOf(tokens, size));
    }

    /**
     * Checks a single input using the given wildcard expression.
     *
     * @param pattern the wildcard expression
     * @param input the text to match
     * @return whether the whole input matches
     */
    public static boolean matches(String pattern, String input) {
        return compile(pattern).matches(input);
    }

    /**
     * Checks a single input using the compiled expression.
     *
     * @param input the text to match
     * @return whether the whole input matches
     */
    public boolean matches(String input) {
        Objects.requireNonNull(input, "input");
        int offset = 0;
        int token = 0;
        int star = -1;
        int starEnd = 0;
        while (offset < input.length()) {
            int cp = input.codePointAt(offset);
            if (token < tokens.length && (tokens[token] == SINGLE || tokens[token] == cp)) {
                offset += Character.charCount(cp);
                token++;
            } else if (token < tokens.length && tokens[token] == STAR) {
                // First let the star match nothing. Expand it only if the suffix fails.
                star = token++;
                starEnd = offset;
            } else if (star >= 0) {
                starEnd += Character.charCount(input.codePointAt(starEnd));
                offset = starEnd;
                token = star + 1;
            } else {
                return false;
            }
        }
        while (token < tokens.length && tokens[token] == STAR) token++;
        return token == tokens.length;
    }

    @Override
    public boolean test(String input) {
        return matches(input);
    }
}

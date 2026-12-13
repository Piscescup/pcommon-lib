package io.github.piscescup.pcommon.text.unicode;

import java.text.Normalizer;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Operations indexed by Unicode code points or extended grapheme clusters.
 * A grapheme can contain several code points, such as a letter and its accents.
 * Substring indices are zero-based with an exclusive end.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class UnicodeUtils {
    private static final Pattern GRAPHEME = Pattern.compile("\\X");

    private UnicodeUtils() {}

    /**
     * Counts code points, treating a surrogate pair as one code point.
     *
     * @param input the text
     * @return its code point count
     */
    public static int codePointCount(CharSequence input) {
        return Character.codePointCount(input, 0, input.length());
    }

    /**
     * Extracts a range in code point units.
     *
     * @param input the text
     * @param start the first code point
     * @param end the exclusive end
     * @return the selected text
     * @throws IndexOutOfBoundsException if the range is invalid
     */
    public static String substringByCodePoints(CharSequence input, int start, int end) {
        String text = input.toString();
        Objects.checkFromToIndex(start, end, text.length());
        int from = text.offsetByCodePoints(0, start);
        return text.substring(from, text.offsetByCodePoints(from, end - start));
    }

    /**
     * Reverses the code point order. Combining marks move independently of their bases.
     *
     * @param input the text
     * @return the reversed text
     */
    public static String reverseByCodePoints(CharSequence input) {
        return new StringBuilder(input).reverse().toString();
    }

    /**
     * Counts extended grapheme clusters using the JDK's {@code \X} pattern.
     *
     * @param input the text
     * @return the number of graphemes
     */
    public static int graphemeCount(CharSequence input) {
        Matcher matcher = GRAPHEME.matcher(input);
        int count = 0;
        while (matcher.find()) count++;
        return count;
    }

    /**
     * Extracts whole graphemes, preserving combining marks and joined emoji.
     *
     * @param input the text
     * @param start the first grapheme
     * @param end the exclusive end
     * @return the selected text
     * @throws IndexOutOfBoundsException if the range is invalid
     */
    public static String substringByGraphemes(CharSequence input, int start, int end) {
        String text = input.toString();
        Objects.checkFromToIndex(start, end, text.length());
        Matcher matcher = GRAPHEME.matcher(text);
        int from = 0;
        int to = 0;
        for (int i = 0; i < end; i++) {
            if (!matcher.find()) throw new IndexOutOfBoundsException("Grapheme index " + end);
            to = matcher.end();
            if (i < start) from = to;
        }
        return text.substring(from, to);
    }

    /**
     * Applies canonical composition.
     *
     * @param input the text
     * @return the NFC form
     */
    public static String normalizeNFC(CharSequence input) {
        return Normalizer.normalize(input, Normalizer.Form.NFC);
    }

    /**
     * Applies canonical decomposition.
     *
     * @param input the text
     * @return the NFD form
     */
    public static String normalizeNFD(CharSequence input) {
        return Normalizer.normalize(input, Normalizer.Form.NFD);
    }

    /**
     * Applies compatibility composition.
     *
     * @param input the text
     * @return the NFKC form
     */
    public static String normalizeNFKC(CharSequence input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKC);
    }

    /**
     * Applies compatibility decomposition.
     *
     * @param input the text
     * @return the NFKD form
     */
    public static String normalizeNFKD(CharSequence input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKD);
    }
}

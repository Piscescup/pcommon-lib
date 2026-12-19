package io.github.piscescup.pcommon.text.naming;

import io.github.piscescup.pcommon.text.unicode.UnicodeUtils;

/**
 * Creates lowercase ASCII slugs for URL path segments.
 *
 * <p>After {@link UnicodeUtils#stripCombiningMarks(CharSequence)}, each run
 * of characters outside ASCII letters and digits becomes one hyphen between
 * words. Leading and trailing separators are discarded. Scripts with no
 * ASCII decomposition are not transliterated.
 *
 * <pre>{@code
 * Slugify.of(" Crème brûlée / 2026! "); // "creme-brulee-2026"
 * Slugify.of("東京");                    // ""
 * }</pre>
 *
 * <p>This class is stateless and thread-safe. Different inputs may produce
 * the same slug, so callers are responsible for uniqueness.
 *
 * @implNote ASCII case conversion is independent of the default locale.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class Slugify {
    private Slugify() {
    }

    /**
     * Builds a slug from the supplied text.
     *
     * @param input the non-null source text
     * @return the slug, empty when no ASCII letters or digits remain
     */
    public static String of(CharSequence input) {
        String text = UnicodeUtils.stripCombiningMarks(input);
        StringBuilder result = new StringBuilder(text.length());
        boolean separator = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 'A' && c <= 'Z') c = Character.toLowerCase(c);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                if (separator) result.append('-');
                result.append(c);
                separator = false;
            } else {
                separator = !result.isEmpty();
            }
        }
        return result.toString();
    }
}

package io.github.piscescup.pcommon.text.naming;

import io.github.piscescup.pcommon.text.unicode.UnicodeUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SlugifyTest {
    @Test
    void removesAllThreeMarkCategoriesAfterCanonicalDecomposition() {
        assertEquals("eA9😀", UnicodeUtils.stripCombiningMarks("éA\u09039\u20dd😀"));
        assertEquals("à", UnicodeUtils.normalizeNFC("a\u0300"));
        assertEquals("a", UnicodeUtils.stripCombiningMarks(new StringBuilder("a\u0300")));
        assertThrows(NullPointerException.class, () -> UnicodeUtils.stripCombiningMarks(null));
    }

    @Test
    void generatesLowercaseAsciiWordsWithNoLeadingOrTrailingSeparator() {
        assertEquals("creme-brulee-2026", Slugify.of(" Crème BRÛLÉE / 2026! "));
        assertEquals("a-z-0-9", Slugify.of("A_Z : 0@9"));
        assertEquals("cafe-au-lait", Slugify.of("cafe\u0301😀au中国Lait__"));
        assertEquals("", Slugify.of("日本語"));
        assertEquals("", Slugify.of(""));
        assertThrows(NullPointerException.class, () -> Slugify.of(null));
    }
}

package io.github.piscescup.pcommon.text.unicode;

import org.junit.jupiter.api.Test;

import static io.github.piscescup.pcommon.text.unicode.UnicodeUtils.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UnicodeUtilsTest {
    @Test
    void keepsThousandsOfCombiningMarksAndJoinedEmojiInTheirOwnGraphemes() {
        String accented = "e" + "\u0301".repeat(4096);
        String emoji = "👩🏽‍💻";
        String input = accented + emoji + "\r\n";
        assertEquals(3, graphemeCount(input));
        assertEquals(accented, substringByGraphemes(input, 0, 1));
        assertEquals(emoji, substringByGraphemes(input, 1, 2));
        assertEquals("\r\n", substringByGraphemes(input, 2, 3));
        assertEquals(input, normalizeNFD(normalizeNFC(input)));
        assertThrows(IndexOutOfBoundsException.class, () -> substringByGraphemes(input, 3, 4));
    }

    @Test
    void indexesCodePointsAcrossSurrogatePairs() {
        String input = "A😀中";
        assertEquals(3, codePointCount(input));
        assertEquals("😀", substringByCodePoints(input, 1, 2));
        assertEquals("中😀A", reverseByCodePoints(input));
        assertEquals("", substringByCodePoints(input, 3, 3));
        assertThrows(IndexOutOfBoundsException.class, () -> substringByCodePoints(input, 3, 4));
        assertThrows(IndexOutOfBoundsException.class, () -> substringByCodePoints(input, 2, 1));
    }

    @Test
    void keepsCombiningMarksAndJoinedEmojiTogether() {
        String family = "👨‍👩‍👧‍👦";
        String text = "e\u0301" + family + "🇨🇳";
        assertEquals(7, codePointCount(family));
        assertEquals(3, graphemeCount(text));
        assertEquals(family, substringByGraphemes(text, 1, 2));
        assertEquals("e\u0301", substringByGraphemes(text, 0, 1));
        assertEquals("🇨🇳", substringByGraphemes(text, 2, 3));
        assertEquals("", substringByGraphemes(text, 3, 3));
        assertEquals("", substringByGraphemes("", 0, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> substringByGraphemes(text, 4, 4));
        assertThrows(IndexOutOfBoundsException.class, () -> substringByGraphemes(text, -1, 1));
    }

    @Test
    void distinguishesCanonicalAndCompatibilityNormalization() {
        assertEquals("é", normalizeNFC("e\u0301"));
        assertEquals("e\u0301", normalizeNFD("é"));
        assertEquals("Aé", normalizeNFKC("Ａe\u0301"));
        assertEquals("Ae\u0301", normalizeNFKD("Ａé"));
    }
}

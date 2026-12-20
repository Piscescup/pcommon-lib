package io.github.piscescup.pcommon.text.unicode;

import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.piscescup.pcommon.text.unicode.TextWidth.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TextWidthTest {
    @Test
    void measuresCommonEastAsianCharactersAndPlainText() {
        assertEquals(0, widthOf(""));
        assertEquals(5, widthOf(new StringBuilder("hello")));
        assertEquals(6, widthOf("éα·…ｱ｡"));
        for (String wide : List.of("中", "か", "カ", "한", "한", "Ａ", "０", "　", "，", "。", "「", "￥", "𠀀")) {
            assertEquals(2, widthOf(wide), wide);
        }
        assertEquals(5, widthOf("中e\u0301👩‍💻"));
    }

    @Test
    void distinguishesTextAndEmojiPresentationWithinWholeGraphemes() {
        for (String emoji : List.of("😀", "🇨🇳", "👩🏽‍💻", "👨‍👩‍👧‍👦", "🏳️‍🌈", "1️⃣", "#\u20E3", "❤️", "✈️")) {
            assertEquals(2, widthOf(emoji), emoji);
            assertEquals(4, widthOf(emoji + emoji), emoji);
            assertEquals(List.of(emoji, "x"), wrap(emoji + "x", 1), emoji);
            assertEquals(emoji, truncate(emoji + "x", 2, ""), emoji);
        }
        assertEquals(1, widthOf("❤"));
        assertEquals(1, widthOf("✈\uFE0E"));
        assertEquals(1, widthOf("☕\uFE0E"));
        assertEquals(1, widthOf("A\uFE0F"));
        assertEquals(2, widthOf("中\uFE00"));
    }

    @Test
    void givesMarksAndFormatControlsNoIndependentWidth() {
        assertEquals(0, widthOf("\u0000\t\u001b\u200B\u200C\u200D\u2060\uFEFF"));
        assertEquals(0, widthOf("\u0301\uFE0E\uFE0F\u20E3"));
        assertEquals(1, widthOf("e" + "\u0301".repeat(4096)));
        assertEquals(2, widthOf("a\u200Bb"));
        assertEquals(List.of("a\u200B", "b"), wrap("a\u200Bb", 1));
    }

    @Test
    void padsByColumnsWithoutShorteningLongerText() {
        String text = "e\u0301中🇨🇳";
        assertEquals("  " + text, padStart(text, 7));
        assertEquals(text + "  ", padEnd(new StringBuilder(text), 7));
        assertEquals(text, padStart(text, 5));
        assertEquals(text, padEnd(text, 0));
        assertEquals("   ", padEnd("", 3));
    }

    @Test
    void compensatesWhenTheNearestSpaceJoinsAVisibleGrapheme() {
        for (String text : List.of("🏽", "\u0E33", "\uFF9E", "\u0301🏽x")) {
            int width = widthOf(text) + 1;
            assertEquals("  " + text, padStart(text, width));
            assertEquals(width, widthOf(padStart(text, width)));
            assertEquals(text, padStart(text, width - 1));
        }
        assertEquals("\u0D4E   ", padEnd("\u0D4E", 3));
        assertEquals(3, widthOf(padEnd("\u0D4E", 3)));
        assertEquals(" \u0301", padStart("\u0301", 1));
        assertEquals("🧑🏽 ", padEnd("🧑🏽", 3));
    }

    @Test
    void reservesWholeMarkerOrClipsItAtAGraphemeBoundary() {
        String text = "中e\u0301👩‍💻";
        assertEquals(text, truncate(text, 5, "a long marker"));
        assertEquals("中e\u0301…", truncate(text, 4, "…"));
        assertEquals("中e\u0301", truncate(text, 4, ""));
        assertEquals("中…", truncate(text, 3, "…"));
        assertEquals("..", truncate(text, 2, "..."));
        assertEquals("🇨🇳", truncate(text, 2, "🇨🇳!"));
        assertEquals("", truncate(text, 1, "🇨🇳"));
        assertEquals("", truncate(text, 1, ""));
        assertEquals("", truncate(text, 0, "…"));
        assertEquals("", truncate("✈abc", 1, "\uFE0F"));
        assertEquals("\uFE0FX", truncate("✈abc", 2, "\uFE0FX"));
    }

    @Test
    void wrapsWithoutDroppingSpacesEmptyLinesOrAnOversizedGrapheme() {
        assertEquals(List.of(""), wrap("", 1));
        assertEquals(List.of(" a", " ", "中", "b "), wrap(" a 中b ", 2));
        assertEquals(List.of("e\u0301", "中", "a"), wrap("e\u0301中a", 1));
        assertEquals(List.of("", "中", "", "x", ""), wrap("\r\n中\n\rx\r", 1));
        assertEquals(List.of("中", "🐈", ""), wrap("中🐈\n", 1));
        assertEquals(List.of("ab", "cd", ""), wrap("ab\r\ncd\r\n", 2));
        var input = new StringBuilder("中ab");
        var lines = wrap(input, 2);
        input.setLength(0);
        assertEquals(List.of("中", "ab"), lines);
        assertThrows(UnsupportedOperationException.class, lines::clear);
    }

    @Test
    void acceptsLineBreaksOnlyInWrap() {
        for (String separator : List.of("\n", "\r", "\r\n", "\u000B", "\f", "\u0085", "\u2028", "\u2029")) {
            String text = "a" + separator + "b";
            assertEquals(List.of("a", "b"), wrap(text, 10));
            assertThrows(IllegalArgumentException.class, () -> widthOf(text));
            assertThrows(IllegalArgumentException.class, () -> padStart(text, 2));
            assertThrows(IllegalArgumentException.class, () -> padEnd(text, 2));
            assertThrows(IllegalArgumentException.class, () -> truncate(text, 0, ""));
            assertThrows(IllegalArgumentException.class, () -> truncate("x", 5, separator));
        }
    }

    @Test
    void rejectsNullAndInvalidWidths() {
        assertThrows(NullPointerException.class, () -> widthOf(null));
        assertThrows(NullPointerException.class, () -> padStart(null, 0));
        assertThrows(NullPointerException.class, () -> padEnd(null, 0));
        assertThrows(NullPointerException.class, () -> truncate(null, 1, "…"));
        assertThrows(NullPointerException.class, () -> truncate("", 0, null));
        assertThrows(NullPointerException.class, () -> wrap(null, 1));
        assertThrows(IllegalArgumentException.class, () -> padStart("", -1));
        assertThrows(IllegalArgumentException.class, () -> padEnd("", -1));
        assertThrows(IllegalArgumentException.class, () -> truncate("", -1, ""));
        assertThrows(IllegalArgumentException.class, () -> wrap("", 0));
        assertThrows(IllegalArgumentException.class, () -> wrap("", -1));
    }
}

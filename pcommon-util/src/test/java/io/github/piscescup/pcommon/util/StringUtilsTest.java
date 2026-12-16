package io.github.piscescup.pcommon.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class StringUtilsTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\r\n", "\u2003", "\u00a0", " 水😀 "})
    void distinguishesEmptyBlankAndMissingText(String text) {
        boolean missing = text == null;
        boolean empty = missing || text.isEmpty();
        boolean blank = missing || text.isBlank();
        assertEquals(missing, StringUtils.isNull(text));
        assertEquals(!missing, StringUtils.isNotNull(text));
        assertEquals(empty, StringUtils.isEmpty(text));
        assertEquals(!empty, StringUtils.isNotEmpty(text));
        assertEquals(blank, StringUtils.isBlank(text));
        assertEquals(!blank, StringUtils.isNotBlank(text));
        assertEquals(missing ? 0 : text.length(), StringUtils.length(text));
    }

    @Test
    void trimmingOnlyUsesTheFallbackForNull() {
        assertNull(StringUtils.trim(null));
        assertEquals("fallback", StringUtils.trimOrDefault(null, "fallback"));
        assertEquals("", StringUtils.trimOrDefault(" \n", "fallback"));
        assertEquals("", StringUtils.trimOrEmpty(null));
        assertEquals("text", StringUtils.trimOrEmpty(" text\t"));
        assertEquals("\u2003", StringUtils.trim("\u2003"));
    }

    @Test
    void requiresAtLeastOneLetterAndIgnoresNonLetters() {
        assertFalse(StringUtils.isAllUpper(null));
        assertFalse(StringUtils.isAllUpper(""));
        assertFalse(StringUtils.isAllUpper("123_!"));
        assertTrue(StringUtils.isAllUpper("HTTP2_OK"));
        assertFalse(StringUtils.isAllUpper("Http2_OK"));
    }

    @Test
    void checksSupplementaryLettersAsCodePoints() {
        var upper = Character.toString(0x10400);
        var lower = Character.toString(0x10428);
        assertTrue(StringUtils.isAllUpper(upper));
        assertTrue(StringUtils.isAllUpper(upper + "A"));
        assertFalse(StringUtils.isAllUpper("A" + lower));
        assertFalse(StringUtils.isAllUpper(lower + upper));
    }
}

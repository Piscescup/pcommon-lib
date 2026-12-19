package io.github.piscescup.pcommon.text.escape;

import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.piscescup.pcommon.text.escape.Unescaper.Policy.PRESERVE;
import static org.junit.jupiter.api.Assertions.*;

class UnescaperTest {
    @Test
    void decodesScalarReferencesAndNeverRescansReplacements() {
        assertEquals("<>&\"'\u00a0😀AA&amp;", Unescaper.html().unescape(
            "&lt;&gt;&amp;&quot;&apos;&nbsp;&#x1f600;&#X41;&#00065;&amp;amp;"));
        assertEquals("plain", Unescaper.html().unescape("plain"));
        assertEquals("&&&&<", Unescaper.html(PRESERVE).unescape("&&&&&lt;"));
        for (String invalid : List.of("&", "&longUnknown;", "&bad;", "&lt", "&#", "&#0;", "&#x;",
            "&#xD800;", "&#1114112;", "&#xGG;", "&#123", "&#１;", "&#-1;")) {
            var error = assertThrows(IllegalArgumentException.class, () -> Unescaper.html().unescape("😀" + invalid));
            assertTrue(error.getMessage().contains("index 2"));
            assertEquals(invalid, Unescaper.html(PRESERVE).unescape(invalid));
        }
    }

    @Test
    void distinguishesJavaFromJsonAndPreservesMalformedEscapesWhenRequested() {
        assertEquals("A' ÿ?7\0z\7", Unescaper.javaString().unescape("\\uuu0041\\'\\s\\377\\777\\0z\\7"));
        assertEquals("/😀\\n", Unescaper.jsonString().unescape("\\/\\ud83d\\ude00\\u005cn"));
        for (String invalid : List.of("\\", "\\'", "\\s", "\\1", "\\q", "\\u123", "\\u１234", "\\uu0000")) {
            assertThrows(IllegalArgumentException.class, () -> Unescaper.jsonString().unescape(invalid));
            assertEquals(invalid, Unescaper.jsonString(PRESERVE).unescape(invalid));
        }
        for (String invalid : List.of("\\/", "\\.", "\\8", "\\u0x00")) {
            assertThrows(IllegalArgumentException.class, () -> Unescaper.javaString().unescape(invalid));
            assertEquals(invalid + "\n", Unescaper.javaString(PRESERVE).unescape(invalid + "\\n"));
        }
        assertThrows(NullPointerException.class, () -> Unescaper.jsonString(null));
        assertThrows(NullPointerException.class, () -> Unescaper.html(null));
        assertThrows(NullPointerException.class, () -> Unescaper.javaString(null));
    }

    @Test
    void roundTripsEveryUtf16CodeUnit() {
        var text = new StringBuilder();
        for (int i = 0; i <= Character.MAX_VALUE; i++) text.append((char) i);
        String all = text.toString();
        assertEquals(all, Unescaper.jsonString().unescape(Escaper.jsonString().escape(all)));
        assertEquals(all, Unescaper.javaString().unescape(Escaper.javaString().escape(all)));
        assertEquals(all, Unescaper.html().unescape(Escaper.htmlAttribute().escape(all)));
    }

    @Test
    void xmlProtectsQuotedWhitespaceAndRejectsIllegalCharacters() {
        String input = "&<>\"'😀\r\n\t";
        assertEquals("&amp;&lt;&gt;\"'😀&#13;\n\t", Escaper.xmlText().escape(input));
        assertEquals("&amp;&lt;&gt;&quot;&apos;😀&#13;&#10;&#9;", Escaper.xmlAttribute().escape(input));
        for (int cp : new int[] {0, 1, 31, 0xd800, 0xdfff, 0xfffe, 0xffff}) {
            assertThrows(IllegalArgumentException.class, () -> Escaper.xmlText().escape(Character.toString(cp)));
        }
        assertEquals("\ue000", Escaper.xmlText().escape("\ue000"));
        assertEquals("&lt;!&#45;&#45;&amp;&#45;&#45;&gt;", Escaper.htmlComment().escape("<!--&-->"));
    }

    @Test
    void csvOnlyQuotesFieldsRequiringQuotesAndDoublesInnerQuotes() {
        assertEquals("", Escaper.csvField().escape(""));
        assertEquals(" a ", Escaper.csvField().escape(" a "));
        assertEquals("\"a,\"\"b\"\"\"", Escaper.csvField().escape("a,\"b\""));
        assertEquals("\"\"\"\"", Escaper.csvField().escape("\""));
        assertEquals("\"\r\"", Escaper.csvField().escape("\r"));
        assertEquals("\"\n\"", Escaper.csvField().escape("\n"));
    }
}

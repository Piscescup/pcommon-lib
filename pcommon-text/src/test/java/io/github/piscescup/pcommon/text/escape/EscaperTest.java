package io.github.piscescup.pcommon.text.escape;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EscaperTest {
    @Test
    void separatesHtmlTextAndQuotedAttributes() {
        String source = "<Java> & \"'😀";
        assertEquals("&lt;Java&gt; &amp; \"'😀", Escaper.htmlText().escape(source));
        assertEquals("&lt;Java&gt; &amp; &quot;&#39;😀", Escaper.htmlAttribute().escape(source));
    }

    @Test
    void escapesControlCharactersQuotesAndUnpairedSurrogates() {
        String source = "\b\f\n\r\t\"\\中😀" + (char) 0 + (char) 31 + (char) 0xD800;
        String expected = "\\b\\f\\n\\r\\t\\\"\\\\中😀\\u0000\\u001f\\ud800";
        assertEquals(expected, Escaper.jsonString().escape(source));
        assertEquals(expected, Escaper.javaString().escape(source));
        assertEquals("\\u007f", Escaper.javaString().escape("\u007F"));
        assertEquals("\u007F", Escaper.jsonString().escape("\u007F"));
    }

    @Test
    void snapshotsRulesAndDoesNotEscapeReplacementTextAgain() {
        var builder = Escaper.builder().addEscape('a', "&").addEscape('&', "and")
            .addEscape('!', "").addEscape(0x1F600, "smile");
        var first = builder.build();
        builder.addEscape('a', "$1\\");
        assertEquals("&andsmile", first.escape("a&!😀"));
        assertEquals("$1\\", builder.build().escape("a"));
        assertEquals("plain", Escaper.builder().build().escape("plain"));
    }

    @Test
    void rejectsInvalidRulesAndNullInput() {
        assertThrows(IllegalArgumentException.class, () -> Escaper.builder().addEscape(-1, "bad"));
        assertThrows(NullPointerException.class, () -> Escaper.builder().addEscape('a', null));
        assertThrows(NullPointerException.class, () -> Escaper.htmlText().escape(null));
    }
}

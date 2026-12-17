package io.github.piscescup.pcommon.text.format;

import org.junit.jupiter.api.Test;

import static io.github.piscescup.pcommon.text.format.StringFormatter.format;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StringFormatterTest {
    @Test
    void incompleteFieldsAndTrailingEscapesDoNotConsumeArguments() {
        assertEquals("{12", format("{12"));
        assertEquals("{", format("{"));
        assertEquals("{-1} value\\", format("{-1} {}\\", "value"));
    }

    @Test
    void supportsSequentialAndRepeatedIndexedArguments() {
        assertEquals("Hello, Java! 25", format("Hello, {}! {}", "Java", 25));
        assertEquals("b/a/b", format("{1}/{0}/{1}", "a", "b"));
        assertEquals("b a a b", format("{1} {} {0} {}", "a", "b"));
        assertEquals("null", format("{}", (Object) null));
    }

    @Test
    void handlesEscapesAndTreatsArgumentsAsLiteralText() {
        assertEquals("Template: {}, value: 100", format("Template: \\{}, value: {}", 100));
        assertEquals("{1} \\ok", format("\\{1} \\\\{}", "ok"));
        assertEquals("{$1}\\{}", format("{}", "{$1}\\{}"));
        assertEquals("{name} {a} {12 \\z", format("{name} {a} {12 \\z", 3));
    }

    @Test
    void rejectsMissingAndOverflowingArgumentIndexes() {
        assertThrows(IllegalArgumentException.class, () -> format("{} {}", "one"));
        assertThrows(IllegalArgumentException.class, () -> format("{1}", "zero"));
        assertThrows(IllegalArgumentException.class, () -> format("{9999999999999999}", 1));
    }
}

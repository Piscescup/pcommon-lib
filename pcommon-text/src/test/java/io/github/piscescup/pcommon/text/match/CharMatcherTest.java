package io.github.piscescup.pcommon.text.match;

import org.junit.jupiter.api.Test;

import java.util.function.IntPredicate;

import static io.github.piscescup.pcommon.text.match.CharMatcher.*;
import static org.junit.jupiter.api.Assertions.*;

class CharMatcherTest {
    @Test
    void searchSkipsWholeSupplementaryCodePointsAndReturnsUtf16Offsets() {
        var matcher = inRange('a', 'z');
        var input = "😀0aZ";
        assertEquals(3, matcher.indexIn(input));
        assertTrue(matcher.matchesAnyOf(input));
        assertFalse(matcher.matchesNoneOf(input));
        assertEquals(-1, matcher.indexIn("😀0{"));
        assertTrue(matcher.matchesNoneOf("😀0{"));
    }

    @Test
    void composesMatchersAndJdkPredicates() {
        IntPredicate isNotX = cp -> cp != 'x';
        var valid = letter().or(digit()).or(is('_')).and(isNotX);
        assertEquals("a_9中文", valid.retainFrom("xa_9中文!"));
        assertTrue(valid.negate().matches('x'));
        assertTrue(letterOrDigit().matchesAllOf("中文A５"));
        assertTrue(digit().matches('５'));
        assertFalse(asciiDigit().matches('５'));
        assertTrue(upperCase().and(ascii()).matches('A'));
        assertTrue(lowerCase().and(isNot('a')).matches('b'));
    }

    @Test
    void capturesCharacterSetsByValue() {
        var chars = new StringBuilder("a😀");
        var matcher = anyOf(chars);
        chars.append("z");
        assertEquals("a😀", matcher.retainFrom("za😀"));
        assertEquals("z", noneOf("a😀").retainFrom("za😀"));
        assertTrue(inRange('a', 'z').matchesAllOf("az"));
        assertFalse(anyOf("").matches('a'));
    }

    @Test
    void distinguishesOffsetsFromCounts() {
        var matcher = is(0x1F600);
        String input = "😀ab😀";
        assertEquals(0, matcher.indexIn(input));
        assertEquals(4, matcher.lastIndexIn(input));
        assertEquals(2, matcher.countIn(input));
        assertEquals("ab", matcher.removeFrom(input));
        assertEquals("ab", matcher.trimFrom(input));
        assertEquals("😇ab😇", matcher.replaceFrom(input, 0x1F607));
        assertEquals("😀a😀", digit().collapseFrom("12a345", 0x1F600));
        assertEquals(" a b ", whitespace().collapseFrom("  a\t\nb \u2003", ' '));
    }

    @Test
    void handlesEmptyInputsAndShortCircuits() {
        assertTrue(none().matchesAllOf(""));
        assertFalse(any().matchesAnyOf(""));
        assertTrue(any().matchesNoneOf(""));
        assertEquals(-1, none().lastIndexIn("abc"));
        assertEquals("", any().trimFrom("😀"));
        assertFalse(none().and(cp -> fail()).test('a'));
        assertTrue(any().or(cp -> fail()).test('b'));
    }

    @Test
    void rejectsInvalidConfigurations() {
        assertThrows(IllegalArgumentException.class, () -> inRange('z', 'a'));
        assertThrows(IllegalArgumentException.class, () -> is(-1));
        assertThrows(IllegalArgumentException.class, () -> digit().replaceFrom("", 0x110000));
        assertThrows(NullPointerException.class, () -> any().or(null));
    }
}

package io.github.piscescup.pcommon.text.match;

import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.piscescup.pcommon.text.match.WildcardMatcher.matches;
import static org.junit.jupiter.api.Assertions.*;

class WildcardMatcherTest {
    @Test
    void matchesTheWholeInputAndWorksAsAStreamPredicate() {
        var matcher = WildcardMatcher.compile("*.java");
        var names = List.of("A.java", "A.class", "A.java.bak", "中.java", "B.JAVA");
        assertEquals(List.of("A.java", "中.java"), names.stream().filter(matcher).toList());
        assertTrue(matcher.matches(".java"));
        assertFalse(matches("ab", "aab"));
    }

    @Test
    void handlesLongWildcardRunsAndBacktracksAtCodePointBoundaries() {
        var matcher = WildcardMatcher.compile("*".repeat(8192) + "😀?\\*\\?");
        String prefix = "😀中*!".repeat(4096);
        assertTrue(matcher.matches(prefix + "😀🦊*?"));
        assertFalse(matcher.matches(prefix + "😀🦊*!"));

        var singles = WildcardMatcher.compile("?".repeat(8192));
        String exact = "😀".repeat(8192);
        assertTrue(singles.matches(exact));
        assertFalse(singles.matches(exact.substring(2)));
        assertFalse(singles.matches(exact + "a"));
    }

    @Test
    void singleWildcardConsumesOneCodePoint() {
        assertTrue(matches("User?.java", "User😀.java"));
        assertFalse(matches("User?.java", "User12.java"));
        assertTrue(matches("?", "\n"));
        assertFalse(matches("?", ""));
        assertTrue(matches("??", "e\u0301"));
    }

    @Test
    void expandsStarsOnlyAsNeeded() {
        assertTrue(matches("", ""));
        assertTrue(matches("***", ""));
        assertTrue(matches("a**b*c", "abbbb😀c"));
        assertTrue(matches("*a?b*", "xxaabmore"));
        assertTrue(matches("a*b?d*x", "abxdbydzzz/x"));
        assertFalse(matches("a*b?d*x", "abxdbydzzz"));
        assertFalse(matches("*a?b", "ac"));
        assertTrue(matches("*".repeat(10000) + "z", "a".repeat(10000) + "z"));
    }

    @Test
    void treatsEscapedWildcardsAndRegexSyntaxLiterally() {
        assertTrue(matches("\\*\\?\\\\", "*?\\"));
        assertFalse(matches("\\*", ""));
        assertTrue(matches("[a].(b)+$", "[a].(b)+$"));
        assertTrue(matches("a\\b\\", "a\\b\\"));
        assertTrue(matches("x*\\?y", "x😀?y"));
        assertThrows(NullPointerException.class, () -> WildcardMatcher.compile(null));
    }
}

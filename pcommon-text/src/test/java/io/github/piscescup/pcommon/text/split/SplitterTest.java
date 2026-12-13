package io.github.piscescup.pcommon.text.split;

import io.github.piscescup.pcommon.text.match.CharMatcher;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class SplitterTest {
    @Test
    void keepsLiteralSeparatorsAndEmptyPieces() {
        assertEquals(List.of("", "a", "", ""), Splitter.on(".$").split(".$a.$.$"));
        assertEquals(List.of(""), Splitter.on('|').split(""));
        assertArrayEquals(new String[]{"a", "b", ""}, Splitter.on("::").splitToArray("a::b::"));
        assertThrows(UnsupportedOperationException.class, () -> Splitter.on(',').split("a").clear());
    }

    @Test
    void trimsBeforeOmittingAndKeepsConfigurationsIndependent() {
        var raw = Splitter.on(',');
        var clean = raw.omitEmptyStrings().trimResults();
        assertEquals(List.of("a", "b"), clean.split(" a, ,\tb ,"));
        assertEquals(List.of(" a", " ", "\tb ", ""), raw.split(" a, ,\tb ,"));
        assertEquals(List.of("a", "b"), raw.trimResults(CharMatcher.is('_')).split("_a,b__"));
        assertTrue(clean.split(" ,\t,").isEmpty());
    }

    @Test
    void limitsOnlyEmittedPiecesAndPreservesTheRemainder() {
        var splitter = Splitter.on(',').limit(2).trimResults().omitEmptyStrings();
        assertEquals(List.of("a", "b, c"), splitter.split(" ,a, , b, c "));
        assertEquals(List.of("a"), splitter.split(",a, ,"));
        assertEquals(List.of("a,b"), splitter.limit(1).split(" , a,b "));
        assertEquals(List.of("a", ""), Splitter.on(',').limit(2).split("a,"));
        assertEquals(List.of("a,b,c"), Splitter.on(',').limit(1).split("a,b,c"));
    }

    @Test
    void matchesRegexAndCodePointSeparators() {
        var regex = Splitter.on(Pattern.compile("\\s+"));
        assertEquals(List.of("a", "b", "c"), regex.split("a  b\tc"));
        assertEquals(List.of("d", "e"), regex.split("d\ne"));
        assertEquals(List.of("a", "b", "c"), Splitter.onPattern("[,;]+").split("a;,b;c"));
        assertEquals(List.of("a", "b", ""), Splitter.on(CharMatcher.anyOf("😀|")).split("a😀b|"));
    }

    @Test
    void fixedLengthUsesWholeCodePointsAndNoExtraPieceAtTheEnd() {
        var fixed = Splitter.fixedLength(2);
        assertEquals(List.of("a😀", "bc"), fixed.split("a😀bc"));
        assertEquals(List.of("a😀", "b"), fixed.split("a😀b"));
        assertEquals(List.of("ab", "cdefg"), fixed.limit(2).split("abcdefg"));
        assertEquals(List.of(""), fixed.split(""));
    }

    @Test
    void takesAnInputSnapshotAndSplitsOnlyAsFarAsNeeded() {
        var count = new AtomicInteger();
        var splitter = Splitter.on(cp -> {
            count.incrementAndGet();
            return cp == ',';
        });
        var input = new StringBuilder("a,b,c");
        var pieces = splitter.splitToStream(input);
        input.setCharAt(0, 'x');
        assertEquals(0, count.get());
        assertEquals("a", pieces.findFirst().orElseThrow());
        assertEquals(2, count.get());
    }

    @Test
    void validatesMalformedRulesAndZeroLengthMatches() {
        assertThrows(IllegalArgumentException.class, () -> Splitter.on(""));
        assertThrows(IllegalArgumentException.class, () -> Splitter.fixedLength(0));
        assertThrows(IllegalArgumentException.class, () -> Splitter.on(',').limit(-1));
        assertThrows(IllegalArgumentException.class, () -> Splitter.onPattern("a*"));
        assertThrows(IllegalArgumentException.class, () -> Splitter.onPattern("(?=x)").split("ax"));
    }

    @Test
    void splitsMapsOnTheFirstInnerDelimiterAndRejectsAmbiguity() {
        var splitter = Splitter.on('&').trimResults().omitEmptyStrings().withKeyValueSeparator('=');
        var entries = splitter.split(" name = PiscesCup & token=a=b && empty=");
        assertEquals(Map.of("name", "PiscesCup", "token", "a=b", "empty", ""), entries);
        assertEquals(List.of("name", "token", "empty"), List.copyOf(entries.keySet()));
        assertThrows(UnsupportedOperationException.class, entries::clear);
        assertThrows(IllegalArgumentException.class, () -> splitter.split("a=1& a =2"));
        assertThrows(IllegalArgumentException.class, () -> splitter.split("missing"));
        assertThrows(IllegalArgumentException.class, () -> splitter.split(" =bad"));
        assertThrows(IllegalArgumentException.class, () -> Splitter.on(',').withKeyValueSeparator(""));
    }
}

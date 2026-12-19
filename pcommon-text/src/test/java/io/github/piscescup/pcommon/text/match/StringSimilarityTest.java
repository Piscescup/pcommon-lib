package io.github.piscescup.pcommon.text.match;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.piscescup.pcommon.text.match.StringSimilarity.*;
import static org.junit.jupiter.api.Assertions.*;

class StringSimilarityTest {
    @Test
    void distancesCountSupplementaryCharactersAndSupportRepeatedEdits() {
        assertEquals(3, levenshtein("kitten", "sitting"));
        assertEquals(1, levenshtein("a😀b", new StringBuilder("a🦊b")));
        assertEquals(1, levenshtein("😀", ""));
        assertEquals(1, damerauLevenshtein("x😀", "😀x"));
        assertEquals(2, damerauLevenshtein("CA", "ABC"));
        assertEquals(2, damerauLevenshtein("ABC", "CA"));
        assertEquals(-1, levenshtein("x".repeat(20000), "z".repeat(20000), 1));
        assertEquals(1, levenshtein("a".repeat(20000), "a".repeat(19999) + "b", 1));
    }

    @Test
    void agreesWithFullMatricesForAllSmallWordsIncludingRepeatedLetters() {
        List<String> words = new ArrayList<>();
        generate("", 4, words);
        for (String a : words) {
            for (String b : words) {
                int distance = reference(a, b, false);
                assertEquals(distance, levenshtein(a, b));
                for (int limit = 0; limit <= 4; limit++) {
                    assertEquals(distance > limit ? -1 : distance, levenshtein(a, b, limit),
                        () -> a + " to " + b);
                }
                assertEquals(reference(a, b, true), damerauLevenshtein(a, b), () -> a + " to " + b);
                double score = jaroWinkler(a, b);
                assertTrue(score >= 0 && score <= 1);
                assertEquals(score, jaroWinkler(b, a), 1e-12);
            }
        }
    }

    private static void generate(String prefix, int remaining, List<String> words) {
        words.add(prefix);
        if (remaining > 0) {
            for (String letter : List.of("a", "b", "😀")) generate(prefix + letter, remaining - 1, words);
        }
    }

    // Enumerate every pair of crossed matches, independently of the rolling-row optimization.
    private static int reference(String a, String b, boolean transpose) {
        int[] x = a.codePoints().toArray();
        int[] y = b.codePoints().toArray();
        int[][] d = new int[x.length + 1][y.length + 1];
        for (int i = 0; i <= x.length; i++) d[i][0] = i;
        for (int j = 0; j <= y.length; j++) d[0][j] = j;
        for (int i = 1; i <= x.length; i++) {
            for (int j = 1; j <= y.length; j++) {
                d[i][j] = Math.min(d[i - 1][j], d[i][j - 1]) + 1;
                d[i][j] = Math.min(d[i][j], d[i - 1][j - 1] + (x[i - 1] == y[j - 1] ? 0 : 1));
                if (!transpose) continue;
                for (int k = 1; k < i; k++) {
                    for (int l = 1; l < j; l++) {
                        if (x[k - 1] == y[j - 1] && x[i - 1] == y[l - 1]) {
                            d[i][j] = Math.min(d[i][j], d[k - 1][l - 1] + i - k + j - l - 1);
                        }
                    }
                }
            }
        }
        return d[x.length][y.length];
    }

    @Test
    void winklerBoostsOnlyStrongMatchesAndCapsPrefixLength() {
        assertEquals(0.96111111, jaroWinkler("MARTHA", "MARHTA"), 1e-7);
        assertEquals(0.81333333, jaroWinkler("DIXON", "DICKSONX"), 1e-7);
        assertEquals(7.0 / 12.0, jaroWinkler("ab", "axxx"), 1e-7);
        assertEquals(1.0, jaroWinkler("😀abcd", "😀abcd"));
        assertEquals(0.0, jaroWinkler("a", "b"));
        assertEquals(0.92, jaroWinkler("😀abcd", "😀abce"), 1e-7);
    }

    @Test
    void closestBreaksTiesByInputOrderAndStopsAtExactMatch() {
        assertEquals("port", closestMatch("pott", List.of("x", "port", "post"), 2).orElseThrow());
        assertEquals("pott", closestMatch("pott", java.util.Arrays.asList("pot", "pott", null), 1).orElseThrow());
        assertTrue(closestMatch("port", List.of("user"), 1).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> closestMatch("x", List.of(), -1));
        assertThrows(IllegalArgumentException.class, () -> levenshtein("", "", -1));
        assertThrows(NullPointerException.class, () -> jaroWinkler(null, ""));
        assertThrows(NullPointerException.class, () -> damerauLevenshtein("", null));
    }
}

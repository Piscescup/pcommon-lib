package io.github.piscescup.pcommon.function.failable;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class FailablePredicateTest {
    @Test
    void combinesMethodReferencesAndUntypedLambdasWithoutCasts() throws IOException {
        FailablePredicate<String, IOException> present = value -> value != null;
        var blank = present.and(String::isBlank).or(value -> value == null);
        assertTrue(blank.testOrThrow(" "));
        assertTrue(blank.testOrThrow(null));
        assertFalse(blank.testOrThrow("text"));
        assertFalse(present.andTry(String::isEmpty).testOrThrow(null));
        assertTrue(present.orTry(value -> fail("Unexpected evaluation")).testOrThrow("text"));
    }

    @Test
    void supportsOrdinaryAndThrowingPredicatesAtEveryHigherArity() throws IOException {
        FailableBinPredicate<String, String, IOException> two = String::equals;
        var pair = two.and((a, b) -> !a.isEmpty()).or((a, b) -> a.startsWith(b))
            .andTry((a, b) -> a.length() > b.length()).orTry((a, b) -> a.endsWith(b));
        assertTrue(pair.testOrThrow("ab", "a"));
        assertFalse(pair.testOrThrow("ab", "c"));

        FailableTriPredicate<Integer, Integer, Integer, IOException> three = (a, b, c) -> a + b == c;
        var triple = three.and((a, b, c) -> c > 0).or((a, b, c) -> c == 0)
            .andTry((a, b, c) -> a < b).orTry((a, b, c) -> a == b);
        assertTrue(triple.testOrThrow(1, 2, 3));
        assertFalse(triple.testOrThrow(2, 1, 3));

        FailableQuadPredicate<Integer, Integer, Integer, Integer, IOException> four =
            (a, b, c, d) -> a + b == c + d;
        var quad = four.and((a, b, c, d) -> a > 0).or((a, b, c, d) -> b == 0)
            .andTry((a, b, c, d) -> c > 0).orTry((a, b, c, d) -> d == 0);
        assertTrue(quad.testOrThrow(1, 2, 2, 1));
        assertFalse(quad.testOrThrow(1, 2, 3, 4));

        FailableQuinPredicate<Integer, Integer, Integer, Integer, Integer, IOException> five =
            (a, b, c, d, e) -> a + b + c + d == e;
        var quin = five.and((a, b, c, d, e) -> a > 0).or((a, b, c, d, e) -> b == 0)
            .andTry((a, b, c, d, e) -> c > 0).orTry((a, b, c, d, e) -> e == 0);
        assertTrue(quin.testOrThrow(1, 2, 3, 4, 10));
        assertFalse(quin.testOrThrow(1, 2, 3, 4, 11));
    }

    @Test
    void preservesShortCircuitingAndPropagatesTheOriginalException() throws IOException {
        var error = new IOException("unavailable");
        FailablePredicate<String, IOException> yes = value -> true;
        FailablePredicate<String, IOException> no = value -> false;
        FailablePredicate<String, IOException> broken = value -> {
            throw error;
        };
        assertFalse(no.andTry(broken).testOrThrow("a"));
        assertTrue(yes.orTry(broken).testOrThrow("a"));
        assertSame(error, assertThrows(IOException.class, () -> yes.andTry(broken).testOrThrow("a")));
        assertSame(error, assertThrows(IOException.class, () -> no.orTry(broken).testOrThrow("a")));
        assertSame(error, assertThrows(IOException.class,
            () -> broken.or(value -> fail("Unexpected evaluation")).testOrThrow("a")));
        assertThrows(NullPointerException.class, () -> yes.and(null));
        assertThrows(NullPointerException.class, () -> yes.or(null));
        assertThrows(NullPointerException.class, () -> yes.andTry(null));
        assertThrows(NullPointerException.class, () -> yes.orTry(null));
    }
}

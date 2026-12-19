package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.entry.BinEntry;
import io.github.piscescup.pcommon.lang.entry.Entry;
import io.github.piscescup.pcommon.lang.entry.QuadEntry;
import io.github.piscescup.pcommon.lang.entry.QuinEntry;
import io.github.piscescup.pcommon.lang.entry.TriEntry;
import org.junit.jupiter.api.Test;

import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class TupleAdaptersTest {
    @Test
    void roundTripsAllAritiesWithMixedTypesAndNullableComponents() {
        BinFunction<Integer, String, String> two = (a, b) -> a + b;
        TriFunction<String, Integer, Boolean, String> three = (a, b, c) -> a + b + c;
        QuadFunction<String, Integer, Boolean, Long, String> four = (a, b, c, d) -> a + b + c + d;
        QuinFunction<String, Integer, Boolean, Long, Double, String> five = (a, b, c, d, e) -> a + b + c + d + e;

        assertEquals("1a", BinFunction.fromTupled(two.tupled()).apply(1, "a"));
        assertEquals("a1false", TriFunction.fromTupled(three.tupled()).apply("a", 1, false));
        assertEquals("a2true3", QuadFunction.fromTupled(four.tupled()).apply("a", 2, true, 3L));
        assertEquals("a2null34.5", QuinFunction.fromTupled(five.tupled()).apply("a", 2, null, 3L, 4.5));
        assertThrows(NullPointerException.class, () -> four.tupled().apply(null));
        assertThrows(NullPointerException.class, () -> five.tupled().apply(null));
    }

    @Test
    void acceptsAFunctionOfASupertypeAndPacksInOrder() {
        Function<Entry, Entry> identity = Function.identity();
        assertEquals(new BinEntry<>(1, 2), BinFunction.fromTupled(identity).apply(1, 2));
        assertEquals(new TriEntry<>(1, 2, 3), TriFunction.fromTupled(identity).apply(1, 2, 3));
        assertEquals(new QuadEntry<>(1, 2, 3, null), QuadFunction.fromTupled(identity).apply(1, 2, 3, null));
        assertEquals(new QuinEntry<>(1, 2, 3, 4, 5), QuinFunction.fromTupled(identity).apply(1, 2, 3, 4, 5));
    }

    @Test
    void rejectsMissingFunctionsAtAdaptationTime() {
        assertThrows(NullPointerException.class, () -> BinFunction.fromTupled(null));
        assertThrows(NullPointerException.class, () -> TriFunction.fromTupled(null));
        assertThrows(NullPointerException.class, () -> QuadFunction.fromTupled(null));
        assertThrows(NullPointerException.class, () -> QuinFunction.fromTupled(null));
    }
}

package io.github.piscescup.pcommon.function;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class FunctionCompositionTest {
    @Test
    void transformingEveryParameterAndTheResultPreservesArgumentOrder() {
        QuinFunction<String, Integer, Long, Boolean, Character, String> format =
            (a, b, c, d, e) -> a + "/" + b + "/" + c + "/" + d + "/" + e;
        var parse = format.composeX1(String::strip)
            .<String>composeX2(Integer::parseInt)
            .<String>composeX3(Long::parseLong)
            .composeX4(Boolean::parseBoolean)
            .composeX5((String s) -> s.charAt(0))
            .andThen(result -> "[" + result + "]");
        assertEquals("[id/2/3000000000/true/x]", parse.apply(" id ", "02", "3000000000", "true", "xyz"));
        assertThrows(NullPointerException.class, () -> parse.composeX3(null));
        assertThrows(NullPointerException.class, () -> parse.andThen(null));
    }

    @Test
    void partialApplicationCurryingAndReversalAgreeAtEachArity() {
        QuinFunction<String, String, String, String, String, String> join = (a, b, c, d, e) -> a + b + c + d + e;
        var four = join.apply("a");
        var three = four.apply("b");
        var two = three.apply("c");
        assertEquals("abcde", two.apply("d").apply("e"));
        assertEquals("abcde", join.apply("a", "b", "c", "d").apply("e"));
        assertEquals("abcde", join.apply("a", "b", "c").apply("d", "e"));
        assertEquals("abcde", join.apply("a", "b").apply("c", "d", "e"));
        assertEquals("abcde", join.curried().apply("a").apply("b").apply("c").apply("d").apply("e"));
        assertEquals("abcde", four.curried().apply("b").apply("c").apply("d").apply("e"));
        assertEquals("abcde", TriFunction.fromCurried(three.curried()).apply("c", "d", "e"));
        assertEquals("abcde", BinFunction.fromCurried(two.curried()).apply("d", "e"));
        assertEquals("abcde", join.reversed().apply("e", "d", "c", "b", "a"));
        assertEquals("abcde", four.reversed().apply("e", "d", "c", "b"));
        assertEquals("abcde", three.reversed().apply("e", "d", "c"));
        assertEquals("abcde", two.reversed().apply("e", "d"));
    }

    @Test
    void consumersDeferSideEffectsAndStopAtTheFirstFailure() {
        var history = new ArrayList<String>();
        QuinConsumer<String, String, String, String, String> record =
            (a, b, c, d, e) -> history.add(a + b + c + d + e);
        var last = record.accept("a").accept("b").accept("c").accept("d");
        var curried = record.curried().apply("1").apply("2").apply("3").apply("4");
        assertTrue(history.isEmpty());
        last.accept("e");
        curried.accept("5");
        record.reversed().accept("a", "b", "c", "d", "e");
        var failure = new IllegalStateException("stop");
        var pipeline = record.andThen((a, b, c, d, e) -> {
            throw failure;
        }).andThen(record);
        assertSame(failure, assertThrows(IllegalStateException.class,
            () -> pipeline.accept("f", "g", "h", "i", "j")));
        assertEquals(List.of("abcde", "12345", "edcba", "fghij"), history);
    }

    @Test
    void predicatesShortCircuitAndRetainBoundParameters() {
        QuinPredicate<Integer, Integer, Integer, Integer, Integer> sorted =
            (a, b, c, d, e) -> a < b && b < c && c < d && d < e;
        QuinPredicate<Integer, Integer, Integer, Integer, Integer> unexpected =
            (a, b, c, d, e) -> fail("Unexpected predicate evaluation");
        assertTrue(sorted.or(unexpected).test(1, 2, 3, 4, 5));
        assertFalse(sorted.and(unexpected).test(1, 2, 3, 5, 4));
        assertTrue(sorted.negate().test(1, 2, 3, 5, 4));
        assertTrue(sorted.reversed().test(5, 4, 3, 2, 1));
        assertTrue(sorted.curried().apply(1).apply(2).apply(3).apply(4).test(5));
        assertTrue(sorted.test(1).test(2).test(3).test(4).test(5));
        assertFalse(sorted.test(1, 2, 3, 4).test(4));
        assertFalse(sorted.test(1, 2, 3).reversed().test(4, 5));
        assertTrue(sorted.test(1, 2).<String>composeX2(Integer::parseInt).test(3, "4", 5));
        assertThrows(NullPointerException.class, () -> sorted.and(null));
        assertThrows(NullPointerException.class, () -> sorted.or(null));
    }

    @Test
    void predicatesCacheFalseAndDistinguishPositionsOfNullArguments() {
        var calls = new AtomicInteger();
        TriPredicate<String, String, String> matches = (a, b, c) -> {
            calls.incrementAndGet();
            return a == null;
        };
        var cached = matches.memorized();
        assertSame(cached, cached.memorized());
        assertFalse(cached.test("a", null, "c"));
        assertFalse(cached.test(new String("a"), null, "c"));
        assertTrue(cached.test(null, "a", "c"));
        assertTrue(cached.test(null, "a", "c"));
        assertEquals(2, calls.get());
    }

    @Test
    void memoizedDoubleKeysDistinguishSignedZeroAndReuseEquivalentNaNsWithANullKey() {
        var inputs = new ArrayList<Double>();
        ObjDoubleToObjFunction<String, Object> load = (key, value) -> {
            assertNull(key);
            inputs.add(value);
            return new Object();
        };
        var cached = load.memorized();
        var positive = cached.apply(null, 0d);
        var negative = cached.apply(null, -0d);
        assertNotSame(positive, negative);
        assertSame(positive, cached.apply(null, 0d));
        assertSame(negative, cached.apply(null, -0d));
        var nan = cached.apply(null, Double.NaN);
        assertSame(nan, cached.apply(null, Double.longBitsToDouble(0x7ff8000000000001L)));
        assertEquals(List.of(0d, -0d, Double.NaN), inputs);
    }

    @Test
    void concurrentLookupsComputeOneResultPerDistinctKey() {
        var calls = new AtomicInteger();
        BinFunction<Integer, String, Object> load = (id, name) -> {
            calls.incrementAndGet();
            return new Object();
        };
        var cached = load.memorized();
        var values = IntStream.range(0, 256).parallel().mapToObj(i -> cached.apply(i % 4, null)).toList();
        assertSame(cached, cached.memorized());
        assertEquals(4, calls.get());
        assertEquals(4, values.stream().distinct().count());
        for (int i = 0; i < values.size(); i++) assertSame(values.get(i % 4), values.get(i));
    }
}

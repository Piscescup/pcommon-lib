package io.github.piscescup.pcommon.function;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class FunctionArityTest {
    private static Function<String, String> tag(int position) {
        return text -> position + text;
    }

    @Test
    void functionsTransformEachInputBeforeMappingTheResult() {
        BinFunction<String, String, String> pair = String::concat;
        TriFunction<String, String, String, String> triple = (a, b, c) -> a + b + c;
        QuadFunction<String, String, String, String, String> quad = (a, b, c, d) -> a + b + c + d;

        var two = BinFunction.of(pair).composeX1(tag(1)).composeX2(tag(2)).andThen(s -> "[" + s + "]");
        var three = TriFunction.of(triple).composeX1(tag(1)).composeX2(tag(2)).composeX3(tag(3))
            .andThen(s -> "[" + s + "]");
        var four = QuadFunction.narrow(QuadFunction.of(quad)).composeX1(tag(1)).composeX2(tag(2))
            .composeX3(tag(3)).composeX4(tag(4)).andThen(s -> "[" + s + "]");
        assertEquals("[1a2b]", two.apply("a", "b"));
        assertEquals("[1a2b3c]", three.apply("a", "b").apply("c"));
        assertEquals("[1a2b3c4d]", four.apply("a", "b").apply("c", "d"));
        assertEquals("[1a2b3c4d]", four.apply("a", "b", "c").apply("d"));
        assertThrows(NullPointerException.class, () -> four.apply("a", null, "c"));
    }

    @Test
    void operatorFactoriesKeepTheConstantByIdentityRegardlessOfInputs() {
        var value = new Object();
        var other = new Object();
        assertSame(other, UnaryOperator.identity().apply(other));
        assertSame(value, UnaryOperator.constant(value).apply(other));
        assertSame(value, BinOperator.narrow(BinOperator.constant(value)).apply(other, other));
        assertSame(value, TriOperator.narrow(TriOperator.constant(value)).apply(other, other, other));
        assertSame(value, QuadOperator.narrow(QuadOperator.constant(value)).apply(other, other, other, other));
        assertSame(value, QuinOperator.narrow(QuinOperator.constant(value)).apply(other, other, other, other, other));
        assertSame(value, BinFunction.constant(value).apply(1, "a"));
        assertSame(value, TriFunction.constant(value).apply(1, "a", false));
        assertThrows(NullPointerException.class, () -> UnaryOperator.constant(null));
        assertThrows(NullPointerException.class, () -> BinOperator.of(null));
        assertThrows(NullPointerException.class, () -> TriOperator.narrow(null));
        assertThrows(NullPointerException.class, () -> QuadOperator.constant(null));
        assertThrows(NullPointerException.class, () -> QuinOperator.of(null));
    }

    @Test
    void eachMemoizedFunctionCachesByTheWholeOrderedTuple() {
        var calls = new AtomicInteger();
        QuinFunction<String, String, String, String, String, String> join = (a, b, c, d, e) -> {
            calls.incrementAndGet();
            return a + b + c + d + e;
        };
        var five = QuinFunction.narrow(QuinFunction.of(join)).memorized();
        var four = join.apply("a").memorized();
        var three = join.apply("a", "b").memorized();
        assertSame(five, five.memorized());
        assertSame(four, four.memorized());
        assertSame(three, three.memorized());
        for (int i = 0; i < 2; i++) {
            assertEquals("abcde", five.apply("a", "b", "c", "d", "e"));
            assertEquals("abcde", four.apply("b", "c", "d", "e"));
            assertEquals("abcde", three.apply("c", "d", "e"));
        }
        assertEquals(3, calls.get());
        assertEquals("bacde", five.apply("b", "a", "c", "d", "e"));
        assertEquals("acbde", four.apply("c", "b", "d", "e"));
        assertEquals("abced", three.apply("c", "e", "d"));
        assertEquals(6, calls.get());
    }

    @Test
    void consumersApplyTheCorrectAdapterToEachPositionBeforeDispatch() {
        var events = new ArrayList<String>();
        QuinConsumer<String, String, String, String, String> record = (a, b, c, d, e) -> events.add(a + b + c + d + e);
        var five = QuinConsumer.narrow(record).composeX1(tag(1)).composeX2(tag(2))
            .composeX3(tag(3)).composeX4(tag(4)).composeX5(tag(5));
        var four = QuadConsumer.narrow(record.accept("a")).composeX1(tag(2)).composeX2(tag(3))
            .composeX3(tag(4)).composeX4(tag(5));
        var three = TriConsumer.narrow(record.accept("a", "b")).composeX1(tag(3)).composeX2(tag(4)).composeX3(tag(5));
        var two = BinConsumer.narrow(record.accept("a", "b", "c")).composeX1(tag(4)).composeX2(tag(5));

        five.andThen((a, b, c, d, e) -> events.add("after:" + a + b + c + d + e))
            .accept("a", "b", "c", "d").accept("e");
        four.andThen((b, c, d, e) -> events.add("after:" + b + c + d + e)).accept("b", "c", "d").accept("e");
        three.andThen(TriConsumer.empty()).andThen((c, d, e) -> events.add("after:" + c + d + e))
            .accept("c", "d").accept("e");
        two.reversed().accept("e", "d");
        assertEquals(List.of("1a2b3c4d5e", "after:abcde", "a2b3c4d5e", "after:bcde",
            "ab3c4d5e", "after:cde", "abc4d5e"), events);
    }

    @Test
    void curriedConsumersWaitForTheLastArgument() {
        var events = new ArrayList<String>();
        QuadConsumer<String, String, String, String> record = (a, b, c, d) -> events.add(a + b + c + d);
        var fromFour = record.curried().apply("a").apply("b").apply("c");
        var fromThree = record.accept("1").curried().apply("2").apply("3");
        var fromTwo = record.accept("A", "B").curried().apply("C");
        assertTrue(events.isEmpty());
        fromFour.accept("d");
        fromThree.accept("4");
        fromTwo.accept("D");
        record.reversed().accept("x", "y", "z", "!");
        assertEquals(List.of("abcd", "1234", "ABCD", "!zyx"), events);
    }

    @Test
    void predicatesRetainTheRightAdaptersAcrossBindingCurryingAndReversal() {
        QuinPredicate<String, String, String, String, String> matches =
            (a, b, c, d, e) -> (a + b + c + d + e).equals("1a2b3c4d5e");
        var five = QuinPredicate.narrow(matches).composeX1(tag(1)).composeX2(tag(2))
            .composeX3(tag(3)).composeX4(tag(4)).composeX5(tag(5));
        var four = QuadPredicate.narrow(matches.test("1a")).composeX1(tag(2)).composeX2(tag(3))
            .composeX3(tag(4)).composeX4(tag(5));
        var three = TriPredicate.of(TriPredicate.narrow(matches.test("1a", "2b")))
            .composeX1(tag(3)).composeX2(tag(4)).composeX3(tag(5));
        var two = BinPredicate.narrow(matches.test("1a", "2b", "3c")).composeX1(tag(4)).composeX2(tag(5));

        assertTrue(five.test("a", "b", "c", "d", "e"));
        assertTrue(four.curried().apply("b").apply("c").apply("d").test("e"));
        assertTrue(four.reversed().test("e", "d", "c", "b"));
        assertFalse(four.test("b", "c").test("e", "d"));
        assertTrue(four.test("b", "c", "d").test("e"));
        assertTrue(three.curried().apply("c").apply("d").test("e"));
        assertTrue(three.reversed().test("e", "d", "c"));
        assertFalse(three.test("c", "d").test("x"));
        assertTrue(two.curried().apply("d").test("e"));
    }

    @ParameterizedTest
    @CsvSource({
        "true,  true,  true,  true",
        "true,  false, false, true",
        "false, true,  false, true",
        "false, false, false, false"
    })
    void predicatesAgreeOnConjunctionDisjunctionAndNegation(boolean a, boolean b, boolean both, boolean either) {
        var left3 = a ? TriPredicate.always() : TriPredicate.never();
        var left4 = a ? QuadPredicate.always() : QuadPredicate.never();
        var left5 = a ? QuinPredicate.always() : QuinPredicate.never();
        var right3 = b ? TriPredicate.always() : TriPredicate.never();
        var right4 = b ? QuadPredicate.always() : QuadPredicate.never();
        var right5 = b ? QuinPredicate.always() : QuinPredicate.never();
        assertEquals(both, left3.and(right3).test(1, 2, 3));
        assertEquals(both, left4.and(right4).test(1, 2, 3, 4));
        assertEquals(both, left5.and(right5).test(1, 2, 3, 4, 5));
        assertEquals(either, left3.or(right3).test(1, 2, 3));
        assertEquals(either, left4.or(right4).test(1, 2, 3, 4));
        assertEquals(either, left5.or(right5).test(1, 2, 3, 4, 5));
        assertEquals(!a, left3.negate().test(1, 2, 3));
        assertEquals(!a, left4.negate().test(1, 2, 3, 4));
        assertEquals(!a, left5.negate().test(1, 2, 3, 4, 5));
    }

    @Test
    void memoizedPredicatesCacheBothOutcomes() {
        var calls = new AtomicInteger();
        QuinPredicate<Integer, Integer, Integer, Integer, Integer> check = (a, b, c, d, e) -> {
            calls.incrementAndGet();
            return a + b + c + d == e;
        };
        var five = check.memorized();
        var four = check.test(1).memorized();
        var two = check.test(1, 2, 3).memorized();
        assertSame(five, five.memorized());
        assertSame(four, four.memorized());
        assertSame(two, two.memorized());
        for (int i = 0; i < 2; i++) {
            assertTrue(five.test(1, 2, 3, 4, 10));
            assertFalse(five.test(1, 2, 3, 4, 11));
            assertTrue(four.test(2, 3, 4, 10));
            assertFalse(four.test(2, 3, 4, 11));
            assertTrue(two.and(BinPredicate.always()).test(4, 10));
            assertFalse(two.or(BinPredicate.never()).test(4, 11));
        }
        assertEquals(6, calls.get());
    }
}

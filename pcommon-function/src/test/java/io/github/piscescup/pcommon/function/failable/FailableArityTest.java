package io.github.piscescup.pcommon.function.failable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class FailableArityTest {
    private static Function<String, String> tag(int position) {
        return text -> position + text;
    }

    @Test
    void compositionAdaptsEachArgumentInItsOwnPosition() throws IOException {
        FailableFunction<String, String, IOException> one = FailableFunction.identity();
        FailableBinFunction<String, String, String, IOException> two = String::concat;
        FailableTriFunction<String, String, String, String, IOException> three = (a, b, c) -> a + b + c;
        FailableQuadFunction<String, String, String, String, String, IOException> four = (a, b, c, d) -> a + b + c + d;
        FailableQuinFunction<String, String, String, String, String, String, IOException> five =
            (a, b, c, d, e) -> a + b + c + d + e;

        assertEquals("1a", one.compose(tag(1)).applyOrThrow("a"));
        assertEquals("1a2b", FailableBinFunction.narrow(two)
            .composeX1(tag(1)).composeX2(tag(2)).applyOrThrow("a", "b"));
        assertEquals("1a2b3c", FailableTriFunction.narrow(three)
            .composeX1(tag(1)).composeX2(tag(2)).composeX3(tag(3)).applyOrThrow("a", "b", "c"));
        assertEquals("1a2b3c4d", FailableQuadFunction.narrow(four)
            .composeX1(tag(1)).composeX2(tag(2)).composeX3(tag(3)).composeX4(tag(4))
            .applyOrThrow("a", "b", "c", "d"));
        assertEquals("1a2b3c4d5e", FailableQuinFunction.narrow(FailableQuinFunction.of(five))
            .composeX1(tag(1)).composeX2(tag(2)).composeX3(tag(3)).composeX4(tag(4)).composeX5(tag(5))
            .applyOrThrow("a", "b", "c", "d", "e"));
    }

    @Test
    void constantFunctionsIgnoreTheirArgumentsAndRejectMissingConstants() throws IOException {
        var marker = new Object();
        FailableFunction<String, Object, IOException> one = FailableFunction.constant(marker);
        FailableBinFunction<String, Integer, Object, IOException> two = FailableBinFunction.constant(marker);
        FailableTriFunction<String, Integer, Long, Object, IOException> three = FailableTriFunction.constant(marker);
        FailableQuadFunction<String, Integer, Long, Boolean, Object, IOException> four =
            FailableQuadFunction.constant(marker);
        FailableQuinFunction<String, Integer, Long, Boolean, Double, Object, IOException> five =
            FailableQuinFunction.constant(marker);
        assertSame(marker, one.applyOrThrow("a"));
        assertSame(marker, two.applyOrThrow("a", 2));
        assertSame(marker, three.applyOrThrow("a", 2, 3L));
        assertSame(marker, four.applyOrThrow("a", 2, 3L, true));
        assertSame(marker, five.applyOrThrow("a", 2, 3L, true, 5d));
        assertThrows(NullPointerException.class, () -> FailableFunction.constant(null));
        assertThrows(NullPointerException.class, () -> FailableBinFunction.constant(null));
        assertThrows(NullPointerException.class, () -> FailableTriFunction.constant(null));
        assertThrows(NullPointerException.class, () -> FailableQuadFunction.constant(null));
        assertThrows(NullPointerException.class, () -> FailableQuinFunction.constant(null));
    }

    @Test
    void consumersDeliverAdaptedValuesOnceAndForwardFailuresUnchanged() throws IOException {
        var events = new ArrayList<String>();
        FailableConsumer<String, IOException> one = events::add;
        FailableBinConsumer<String, String, IOException> two = (a, b) -> events.add(a + b);
        FailableTriConsumer<String, String, String, IOException> three = (a, b, c) -> events.add(a + b + c);
        FailableQuadConsumer<String, String, String, String, IOException> four =
            (a, b, c, d) -> events.add(a + b + c + d);
        FailableQuinConsumer<String, String, String, String, String, IOException> five =
            (a, b, c, d, e) -> events.add(a + b + c + d + e);

        FailableConsumer.narrow(FailableConsumer.of(one)).compose(tag(1)).andThen(FailableConsumer.empty())
            .acceptOrThrow("a");
        FailableBinConsumer.narrow(two).composeX1(tag(1)).composeX2(tag(2))
            .andThenTry(FailableBinConsumer.empty()).acceptOrThrow("a", "b");
        FailableTriConsumer.narrow(three).composeX1(tag(1)).composeX2(tag(2)).composeX3(tag(3))
            .acceptOrThrow("a", "b", "c");
        FailableQuadConsumer.narrow(four).composeX1(tag(1)).composeX2(tag(2)).composeX3(tag(3)).composeX4(tag(4))
            .acceptOrThrow("a", "b", "c", "d");
        FailableQuinConsumer.narrow(five).composeX1(tag(1)).composeX2(tag(2)).composeX3(tag(3))
            .composeX4(tag(4)).composeX5(tag(5)).acceptOrThrow("a", "b", "c", "d", "e");

        var failure = new IOException("stop");
        var chain = one.andThen(value -> {
            throw failure;
        }).andThen(one);
        assertSame(failure, assertThrows(IOException.class, () -> chain.acceptOrThrow("last")));
        assertEquals(List.of("1a", "1a2b", "1a2b3c", "1a2b3c4d", "1a2b3c4d5e", "last"), events);
    }

    @Test
    void predicatesInspectTheAdaptedValuesBeforeTesting() throws IOException {
        FailablePredicate<String, IOException> one = "1a"::equals;
        FailableBinPredicate<String, String, IOException> two = (a, b) -> (a + b).equals("1a2b");
        FailableTriPredicate<String, String, String, IOException> three = (a, b, c) -> (a + b + c).equals("1a2b3c");
        FailableQuadPredicate<String, String, String, String, IOException> four =
            (a, b, c, d) -> (a + b + c + d).equals("1a2b3c4d");
        FailableQuinPredicate<String, String, String, String, String, IOException> five =
            (a, b, c, d, e) -> (a + b + c + d + e).equals("1a2b3c4d5e");
        assertTrue(FailablePredicate.narrow(one).compose(tag(1)).testOrThrow("a"));
        assertTrue(FailableBinPredicate.narrow(two).composeX1(tag(1)).composeX2(tag(2)).testOrThrow("a", "b"));
        assertTrue(FailableTriPredicate.narrow(three).composeX1(tag(1)).composeX2(tag(2)).composeX3(tag(3))
            .testOrThrow("a", "b", "c"));
        assertTrue(FailableQuadPredicate.narrow(four).composeX1(tag(1)).composeX2(tag(2))
            .composeX3(tag(3)).composeX4(tag(4)).testOrThrow("a", "b", "c", "d"));
        assertTrue(FailableQuinPredicate.narrow(five).composeX1(tag(1)).composeX2(tag(2))
            .composeX3(tag(3)).composeX4(tag(4)).composeX5(tag(5)).testOrThrow("a", "b", "c", "d", "e"));
    }

    @ParameterizedTest
    @CsvSource({
        "true,  true,  true,  true",
        "true,  false, false, true",
        "false, true,  false, true",
        "false, false, false, false"
    })
    void checkedAndOrdinaryPredicatesObeyTheSameTruthTable(boolean left, boolean right, boolean both, boolean either)
        throws IOException {
        FailablePredicate<Integer, IOException> one = left ? FailablePredicate.always() : FailablePredicate.never();
        FailableBinPredicate<Integer, Integer, IOException> two =
            left ? FailableBinPredicate.always() : FailableBinPredicate.never();
        FailableTriPredicate<Integer, Integer, Integer, IOException> three =
            left ? FailableTriPredicate.always() : FailableTriPredicate.never();
        FailableQuadPredicate<Integer, Integer, Integer, Integer, IOException> four =
            left ? FailableQuadPredicate.always() : FailableQuadPredicate.never();
        FailableQuinPredicate<Integer, Integer, Integer, Integer, Integer, IOException> five =
            left ? FailableQuinPredicate.always() : FailableQuinPredicate.never();

        assertEquals(!left, one.negate().testOrThrow(1));
        assertEquals(!left, two.negate().testOrThrow(1, 2));
        assertEquals(!left, three.negate().testOrThrow(1, 2, 3));
        assertEquals(!left, four.negate().testOrThrow(1, 2, 3, 4));
        assertEquals(!left, five.negate().testOrThrow(1, 2, 3, 4, 5));

        assertEquals(both, one.and(a -> right).testOrThrow(1));
        assertEquals(both, two.and((a, b) -> right).testOrThrow(1, 2));
        assertEquals(both, three.and((a, b, c) -> right).testOrThrow(1, 2, 3));
        assertEquals(both, four.and((a, b, c, d) -> right).testOrThrow(1, 2, 3, 4));
        assertEquals(both, five.and((a, b, c, d, e) -> right).testOrThrow(1, 2, 3, 4, 5));
        assertEquals(both, one.andTry(a -> right).testOrThrow(1));
        assertEquals(both, two.andTry((a, b) -> right).testOrThrow(1, 2));
        assertEquals(both, three.andTry((a, b, c) -> right).testOrThrow(1, 2, 3));
        assertEquals(both, four.andTry((a, b, c, d) -> right).testOrThrow(1, 2, 3, 4));
        assertEquals(both, five.andTry((a, b, c, d, e) -> right).testOrThrow(1, 2, 3, 4, 5));

        assertEquals(either, one.or(a -> right).testOrThrow(1));
        assertEquals(either, two.or((a, b) -> right).testOrThrow(1, 2));
        assertEquals(either, three.or((a, b, c) -> right).testOrThrow(1, 2, 3));
        assertEquals(either, four.or((a, b, c, d) -> right).testOrThrow(1, 2, 3, 4));
        assertEquals(either, five.or((a, b, c, d, e) -> right).testOrThrow(1, 2, 3, 4, 5));
        assertEquals(either, one.orTry(a -> right).testOrThrow(1));
        assertEquals(either, two.orTry((a, b) -> right).testOrThrow(1, 2));
        assertEquals(either, three.orTry((a, b, c) -> right).testOrThrow(1, 2, 3));
        assertEquals(either, four.orTry((a, b, c, d) -> right).testOrThrow(1, 2, 3, 4));
        assertEquals(either, five.orTry((a, b, c, d, e) -> right).testOrThrow(1, 2, 3, 4, 5));
    }
}

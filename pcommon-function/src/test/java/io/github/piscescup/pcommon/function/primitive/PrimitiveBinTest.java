package io.github.piscescup.pcommon.function.primitive;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PrimitiveBinTest {
    @Test
    void mapsLongArgumentsToAnArbitraryResult() {
        LongBinFunction<String> join = (a, b) -> a + "/" + b;
        assertEquals("4/6", join.composeX1(x -> x + 1).composeX2(x -> x * 2).apply(3, 3));
        assertThrows(NullPointerException.class, () -> join.composeX1(null));
        assertThrows(NullPointerException.class, () -> join.composeX2(null));
    }

    @Test
    void transformsArgumentsAndInvokesConsumersInOrder() {
        var values = new ArrayList<Number>();
        IntBinConsumer ints = (a, b) -> values.add(a - b);
        LongBinConsumer longs = (a, b) -> values.add(a - b);
        DoubleBinConsumer doubles = (a, b) -> values.add(a - b);
        ints.composeX1(x -> x + 1).composeX2(x -> x * 2).andThen(ints).accept(7, 2);
        longs.composeX1(x -> x + 1).composeX2(x -> x * 2).andThen(longs).accept(7, 2);
        doubles.composeX1(x -> x + 1).composeX2(x -> x * 2).andThen(doubles).accept(7.5, 2);
        assertEquals(List.of(4, 5, 4L, 5L, 4.5, 5.5), values);

        var error = new IllegalArgumentException();
        IntBinConsumer broken = (a, b) -> {
            throw error;
        };
        assertSame(error, assertThrows(IllegalArgumentException.class,
            () -> broken.andThen((a, b) -> fail("Unexpected callback")).accept(1, 2)));
        assertThrows(NullPointerException.class, () -> ints.andThen(null));
        assertThrows(NullPointerException.class, () -> longs.composeX1(null));
        assertThrows(NullPointerException.class, () -> doubles.composeX2(null));
    }

    @Test
    void predicatesTransformBothArgumentsAndShortCircuit() {
        IntBinPredicate ints = (a, b) -> a < b;
        LongBinPredicate longs = (a, b) -> a < b;
        DoubleBinPredicate doubles = (a, b) -> a < b;
        assertTrue(ints.composeX1(x -> x - 1).composeX2(x -> x + 1).test(2, 1));
        assertTrue(longs.composeX1(x -> x - 1).composeX2(x -> x + 1).test(2, 1));
        assertTrue(doubles.composeX1(x -> x - 1).composeX2(x -> x + 1).test(2, 1));

        assertTrue(ints.or((a, b) -> fail()).test(1, 2));
        assertFalse(ints.and((a, b) -> fail()).test(2, 1));
        assertTrue(ints.negate().test(2, 1));
        assertTrue(longs.or((a, b) -> fail()).test(1, 2));
        assertFalse(longs.and((a, b) -> fail()).test(2, 1));
        assertTrue(longs.negate().test(2, 1));
        assertTrue(doubles.or((a, b) -> fail()).test(1, 2));
        assertFalse(doubles.and((a, b) -> fail()).test(2, 1));
        assertTrue(doubles.negate().test(2, 1));
        assertThrows(NullPointerException.class, () -> ints.and(null));
        assertThrows(NullPointerException.class, () -> longs.or(null));
        assertThrows(NullPointerException.class, () -> doubles.composeX1(null));
    }

    @Test
    void declaresFunctionalInterfaceChecksForAllSpecializations() {
        for (var type : List.of(BooleanConsumer.class, ByteConsumer.class, CharConsumer.class,
            ShortConsumer.class, LongConsumer.class, FloatConsumer.class, FloatQuinFunction.class,
            IntBinConsumer.class, LongBinConsumer.class, DoubleBinConsumer.class,
            IntBinPredicate.class, LongBinPredicate.class, DoubleBinPredicate.class)) {
            assertTrue(type.isAnnotationPresent(FunctionalInterface.class), type::getSimpleName);
        }
    }
}

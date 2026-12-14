package io.github.piscescup.pcommon.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.BitSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class ArrayUtilsTest {
    static Stream<Arguments> floatCases() {
        return Stream.of(
            arguments(Float.NaN, Float.intBitsToFloat(0x7fc00001), 1f),
            arguments(0f, 0f, -0f),
            arguments(-0f, -0f, 0f),
            arguments(1.25f, 1.25f, 2f),
            arguments(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)
        );
    }

    @ParameterizedTest
    @MethodSource("floatCases")
    void floatSearchAndRemovalUseTheSameEquality(float target, float match, float other) {
        float[] input = {other, match, other, target};
        assertEquals(1, ArrayUtils.indexOf(input, target));
        assertEquals(3, ArrayUtils.indexOf(input, target, 2));
        assertEquals(indices(1, 3), ArrayUtils.indexesOf(input, target));
        assertEquals(indices(3), ArrayUtils.indexesOf(input, target, 2));
        assertEquals(indices(1), ArrayUtils.indexesOf(input, target, 0, 3));
        assertTrue(ArrayUtils.contains(input, target));
        assertFalse(ArrayUtils.contains(new float[]{other}, target));

        float[] withoutFirst = {other, other, target};
        assertArrayEquals(withoutFirst, ArrayUtils.removeElement(input, target));
        assertArrayEquals(withoutFirst, ArrayUtils.removeElements(input, target));
        assertArrayEquals(new float[]{other, other}, ArrayUtils.removeElements(input, target, target));
        assertArrayEquals(new float[]{other, other}, ArrayUtils.removeAllAppearance(input, target));
        assertArrayEquals(new float[]{other, match, other, target}, input);
    }

    static Stream<Arguments> doubleCases() {
        return Stream.of(
            arguments(Double.NaN, Double.longBitsToDouble(0x7ff8000000000001L), 1d),
            arguments(0d, 0d, -0d),
            arguments(-0d, -0d, 0d),
            arguments(1.25d, 1.25d, 2d),
            arguments(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)
        );
    }

    @ParameterizedTest
    @MethodSource("doubleCases")
    void doubleSearchAndRemovalUseTheSameEquality(double target, double match, double other) {
        double[] input = {other, match, other, target};
        assertEquals(1, ArrayUtils.indexOf(input, target));
        assertEquals(3, ArrayUtils.indexOf(input, target, 2));
        assertEquals(indices(1, 3), ArrayUtils.indexesOf(input, target));
        assertEquals(indices(3), ArrayUtils.indexesOf(input, target, 2));
        assertEquals(indices(1), ArrayUtils.indexesOf(input, target, 0, 3));
        assertTrue(ArrayUtils.contains(input, target));
        assertFalse(ArrayUtils.contains(new double[]{other}, target));

        double[] withoutFirst = {other, other, target};
        assertArrayEquals(withoutFirst, ArrayUtils.removeElement(input, target));
        assertArrayEquals(withoutFirst, ArrayUtils.removeElements(input, target));
        assertArrayEquals(new double[]{other, other}, ArrayUtils.removeElements(input, target, target));
        assertArrayEquals(new double[]{other, other}, ArrayUtils.removeAllAppearance(input, target));
        assertArrayEquals(new double[]{other, match, other, target}, input);
    }

    private static BitSet indices(int... positions) {
        BitSet result = new BitSet();
        for (int position : positions) result.set(position);
        return result;
    }
}

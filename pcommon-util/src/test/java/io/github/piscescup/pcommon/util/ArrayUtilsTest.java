package io.github.piscescup.pcommon.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class ArrayUtilsTest {
    @Test
    void nullSearchSkipsNonNullElementsAndRespectsTheStartOffset() {
        String[] input = {"first", null, "last"};
        assertEquals(1, ArrayUtils.indexOf(input, null));
        assertEquals(-1, ArrayUtils.indexOf(input, null, 2));
    }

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

    @Test
    void rangeSearchNeverCallsEqualsOnElementsOutsideTheWindow() {
        Object outside = new Object();
        Object key = new Object() {
            @Override
            public boolean equals(Object other) {
                assertNotSame(outside, other, "Compared an element outside the search range");
                return this == other;
            }
        };
        Object[] input = {outside, key, null, outside};
        assertEquals(indices(1), ArrayUtils.indexesOf(input, key, 1, 3));
        assertEquals(indices(), ArrayUtils.indexesOf(input, key, 3, 3));
    }

    @Test
    void rangeSearchClipsBothEndpointsAndRejectsReversedRanges() {
        assertEquals(indices(0, 2), ArrayUtils.indexesOf(new byte[]{1, 0, 1}, (byte) 1, -2, 4));
        assertEquals(indices(1), ArrayUtils.indexesOf(new short[]{2, 1, 1}, (short) 1, 1, 2));
        assertEquals(indices(), ArrayUtils.indexesOf(new int[]{1, 1}, 1, 2, Integer.MAX_VALUE));
        assertEquals(indices(2), ArrayUtils.indexesOf(new long[]{0, 1, 0}, 0L, 1, 3));
        assertEquals(indices(1), ArrayUtils.indexesOf("abb".toCharArray(), 'b', 0, 2));
        assertEquals(indices(), ArrayUtils.indexesOf(new boolean[]{true}, true, -4, -1));
        assertEquals(indices(0, 2), ArrayUtils.indexesOf(new String[]{null, "x", null}, null, -1, 10));
        assertEquals(indices(), ArrayUtils.indexesOf((String[]) null, null, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> ArrayUtils.indexesOf(new int[0], 0, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> ArrayUtils.indexesOf(new String[0], null, 1, 0));
    }

    @Test
    void repeatedRemovalsRespectMultiplicityAndRetainTheSurvivorsInOrder() {
        String[] source = {null, "a", "b", null, "a", "b", "a"};
        assertArrayEquals(new String[]{"b", null, "b", "a"},
            ArrayUtils.removeElements(source, null, "a", "a", "absent"));
        assertArrayEquals(new String[]{"a", "b", "a", "b", "a"}, ArrayUtils.removeAllAppearance(source, null));
        assertArrayEquals(new String[]{"a", "b", null, "a", "b", "a"}, ArrayUtils.removeElement(source, null));
        assertArrayEquals(new String[]{null, "a", "b", null, "a", "b", "a"}, source);
        assertArrayEquals(new int[]{2, 3, 2}, ArrayUtils.removeElements(new int[]{1, 2, 1, 3, 2}, 1, 1, 1));
        assertArrayEquals(new boolean[]{true, false},
            ArrayUtils.removeElements(new boolean[]{false, true, false, true, false}, true, false, false));
    }

    @Test
    void insertAndRemoveMatchAListForRepeatedAndNullValues() {
        var random = new Random(451);
        String[] choices = {null, "a", "b", "c"};
        for (int round = 0; round < 100; round++) {
            String[] source = random.ints(random.nextInt(20), 0, choices.length)
                .mapToObj(i -> choices[i]).toArray(String[]::new);
            String[] values = random.ints(random.nextInt(8), 0, choices.length)
                .mapToObj(i -> choices[i]).toArray(String[]::new);
            int position = random.nextInt(source.length + 1);
            var expected = new ArrayList<>(Arrays.asList(source));
            expected.addAll(position, Arrays.asList(values));
            var inserted = ArrayUtils.insert(source, position, values);
            assertArrayEquals(expected.toArray(), inserted);
            for (String value : values) expected.remove(value);
            assertArrayEquals(expected.toArray(), ArrayUtils.removeElements(inserted, values));
        }
    }

    @Test
    void primitiveInsertionsKeepBothSidesOfTheSplitInOrder() {
        assertArrayEquals(new byte[]{1, 2, 3, 4}, ArrayUtils.insert(new byte[]{1, 4}, 1, (byte) 2, (byte) 3));
        assertArrayEquals(new short[]{1, 2, 3, 4}, ArrayUtils.insert(new short[]{1, 4}, 1, (short) 2, (short) 3));
        assertArrayEquals(new int[]{1, 2, 3, 4}, ArrayUtils.insert(new int[]{1, 4}, 1, 2, 3));
        assertArrayEquals(new long[]{1, 2, 3, 4}, ArrayUtils.insert(new long[]{1, 4}, 1, 2L, 3L));
        assertArrayEquals(new float[]{1, -0f, 0f, 4}, ArrayUtils.insert(new float[]{1, 4}, 1, -0f, 0f));
        assertArrayEquals(new double[]{1, Double.NaN, 4}, ArrayUtils.insert(new double[]{1, 4}, 1, Double.NaN));
        assertArrayEquals("abcd".toCharArray(), ArrayUtils.insert("ad".toCharArray(), 1, 'b', 'c'));
        assertArrayEquals(new boolean[]{true, false, true}, ArrayUtils.insert(new boolean[]{true, true}, 1, false));
    }

    @Test
    void removingByIndexRetainsTheRuntimeComponentTypeAndChecksBothBounds() {
        Number[] source = new Integer[]{1, 2, 3};
        Number[] result = ArrayUtils.removeByIndex(source, 0);
        assertEquals(Integer[].class, result.getClass());
        assertArrayEquals(new Integer[]{2, 3}, result);
        assertArrayEquals(new int[]{1, 2}, ArrayUtils.removeByIndex(new int[]{1, 2, 3}, 2));
        assertArrayEquals(new byte[0], ArrayUtils.removeByIndex(new byte[]{1}, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.removeByIndex(source, -1));
        assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.removeByIndex(source, source.length));
        assertNull(ArrayUtils.removeByIndex((int[]) null, 0));
    }

    @Test
    void emptyInsertionAtEitherBoundaryStillMakesADefensiveCopy() {
        String[] names = {"one"};
        int[] numbers = {1};
        for (int index : new int[]{0, 1}) {
            var copy = ArrayUtils.insert(names, index);
            assertNotSame(names, copy);
            assertArrayEquals(names, copy);
            var values = ArrayUtils.insert(numbers, index, (int[]) null);
            assertNotSame(numbers, values);
            assertArrayEquals(numbers, values);
        }
        assertNull(ArrayUtils.insert((String[]) null, 0, "a"));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 2})
    void emptyInsertionStillRequiresAValidPosition(int index) {
        assertAll(
            () -> assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.insert(new byte[1], index)),
            () -> assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.insert(new short[1], index)),
            () -> assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.insert(new int[1], index)),
            () -> assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.insert(new long[1], index)),
            () -> assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.insert(new float[1], index)),
            () -> assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.insert(new double[1], index)),
            () -> assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.insert(new char[1], index)),
            () -> assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.insert(new boolean[1], index)),
            () -> assertThrows(IndexOutOfBoundsException.class, () -> ArrayUtils.insert(new String[1], index)),
            () -> assertThrows(IndexOutOfBoundsException.class,
                () -> ArrayUtils.insert(new String[1], index, (String[]) null))
        );
    }

    @Test
    void allocatesEnoughRoomForTheOffsetAndCopiedRange() {
        int[] source = {1, 2, 3};
        assertArrayEquals(new int[]{0, 1, 2}, ArrayUtils.arraycopy(source, 0, 1, 2, int[]::new));
        assertArrayEquals(new int[]{2, 3}, ArrayUtils.arraycopy(source, 1, 0, 2, int[]::new));
        assertArrayEquals(new int[2], ArrayUtils.arraycopy(source, 3, 2, 0, int[]::new));
        assertArrayEquals(new String[]{null, "b"},
            ArrayUtils.arraycopy(new String[]{"a", "b"}, 1, 1, 1, String[]::new));
    }

    @Test
    void checksBothRangesBeforeCallingTheAllocator() {
        int[] source = {1, 2, 3};
        for (var range : new int[][]{{0, -1, 1}, {-1, 0, 1}, {0, 0, -1}, {2, 0, 2}, {0, Integer.MAX_VALUE, 1}}) {
            assertThrows(IndexOutOfBoundsException.class, () ->
                ArrayUtils.arraycopy(source, range[0], range[1], range[2], size -> fail("Unexpected allocation")));
        }
    }

    @Test
    void combinesExplicitArraysAndPreservesTheFirstRuntimeComponentType() {
        Number[] source = new Integer[]{1};
        var merged = ArrayUtils.addAll(source, new Number[]{2});
        assertEquals(Integer[].class, merged.getClass());
        assertArrayEquals(new Integer[]{1, 2}, merged);
        assertEquals(Integer[].class, ArrayUtils.insert(source, 1, 2).getClass());
        assertThrows(IllegalArgumentException.class, () -> ArrayUtils.addAll(source, new Double[]{0.5}));
        assertArrayEquals(new Integer[]{1}, source);

        var strings = new String[]{"one"};
        var left = ArrayUtils.addAll(strings, null);
        var right = ArrayUtils.addAll(null, strings);
        assertArrayEquals(strings, left);
        assertArrayEquals(strings, right);
        assertNotSame(strings, left);
        assertNotSame(strings, right);
        assertNull(ArrayUtils.addAll((String[]) null, null));
    }

    @Test
    void appendsVarargsUsingTheRuntimeTypeProvidedByTheCaller() {
        String[] result = appendOne(new String[0], "one");
        assertArrayEquals(new String[]{"one"}, result);
        assertArrayEquals(new String[]{"one", "two", null}, ArrayUtils.append(result, "two", null));
        assertNotSame(result, ArrayUtils.append(result));
        assertArrayEquals(result, ArrayUtils.append(result, (String[]) null));
        assertThrows(NullPointerException.class, () -> ArrayUtils.append(null, "value"));
        Number[] source = new Integer[]{1};
        assertThrows(ArrayStoreException.class, () -> ArrayUtils.append(source, 1.5));
        assertArrayEquals(new int[]{1, 2, 3}, ArrayUtils.addAll(new int[]{1}, 2, 3));
    }

    @Test
    void keepsReferenceArrayVarargsIndependentFromResults() {
        var base = new String[]{"a", "d"};
        var values = new String[]{"b", "c"};
        var inserted = ArrayUtils.insert(base, 1, values);
        var appended = ArrayUtils.append(base, values);
        values[0] = "changed";
        assertArrayEquals(new String[]{"a", "b", "c", "d"}, inserted);
        assertArrayEquals(new String[]{"a", "d", "b", "c"}, appended);
        assertArrayEquals(base, ArrayUtils.removeElements(base, (String[]) null));
        assertArrayEquals(base, ArrayUtils.removeElements(base));
        assertArrayEquals(base, ArrayUtils.removeElements(inserted, "b", "c"));
    }

    private static <T> T[] appendOne(T[] base, T item) {
        return ArrayUtils.append(base, item);
    }
}

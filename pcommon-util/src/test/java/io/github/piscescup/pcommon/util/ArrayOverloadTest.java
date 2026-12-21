package io.github.piscescup.pcommon.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.BitSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Apply the same examples to each public overload, including reference arrays with a concrete runtime type.
 */
class ArrayOverloadTest {
    private record Kind(Class<?> component, Object a, Object b) {
        Object array(Object... values) {
            var result = Array.newInstance(component, values.length);
            for (int i = 0; i < values.length; i++) {
                Array.set(result, i, values[i]);
            }
            return result;
        }

        Class<?> elementType() {
            return component.isPrimitive() ? component : Object.class;
        }

        Class<?> arrayType() {
            return elementType().arrayType();
        }

        Method method(String name, Class<?>... remaining) throws NoSuchMethodException {
            var parameters = new Class<?>[remaining.length + 1];
            parameters[0] = arrayType();
            System.arraycopy(remaining, 0, parameters, 1, remaining.length);
            return ArrayUtils.class.getMethod(name, parameters);
        }

        void assertContents(Object actual, Object... expected) {
            assertNotNull(actual);
            assertEquals(component.arrayType(), actual.getClass());
            assertEquals(expected.length, Array.getLength(actual));
            for (int i = 0; i < expected.length; i++) {
                assertEquals(expected[i], Array.get(actual, i), "index " + i);
            }
        }

        @Override
        public String toString() {
            return component.arrayType().getSimpleName();
        }
    }

    static Stream<Kind> arrays() {
        return Stream.of(
            new Kind(boolean.class, true, false),
            new Kind(byte.class, Byte.MIN_VALUE, Byte.MAX_VALUE),
            new Kind(short.class, Short.MIN_VALUE, Short.MAX_VALUE),
            new Kind(int.class, Integer.MIN_VALUE, Integer.MAX_VALUE),
            new Kind(long.class, Long.MIN_VALUE, Long.MAX_VALUE),
            new Kind(char.class, '水', '\0'),
            new Kind(float.class, Float.NaN, -0f),
            new Kind(double.class, -0d, 0d),
            new Kind(String.class, "first", "second")
        );
    }

    @ParameterizedTest
    @MethodSource("arrays")
    void nullAndEmptyAreBothEmptyButOnlyNullClonesToNull(Kind kind) throws ReflectiveOperationException {
        var isEmpty = kind.method("isEmpty");
        var isNotEmpty = kind.method("isNotEmpty");
        var clone = kind.method("clone");
        var empty = kind.array();
        var input = kind.array(kind.a());
        assertEquals(true, isEmpty.invoke(null, (Object) null));
        assertEquals(true, isEmpty.invoke(null, empty));
        assertEquals(false, isEmpty.invoke(null, input));
        assertEquals(false, isNotEmpty.invoke(null, (Object) null));
        assertEquals(false, isNotEmpty.invoke(null, empty));
        assertEquals(true, isNotEmpty.invoke(null, input));
        assertNull(clone.invoke(null, (Object) null));
        var copy = clone.invoke(null, input);
        assertNotSame(input, copy);
        kind.assertContents(copy, kind.a());
        Array.set(copy, 0, kind.b());
        kind.assertContents(input, kind.a());
    }

    @ParameterizedTest
    @MethodSource("arrays")
    void growingAtEitherEndPreservesOrderAndComponentType(Kind kind) throws ReflectiveOperationException {
        var add = kind.method("add", kind.elementType());
        var prepend = kind.method("addToFirst", kind.elementType());
        var concat = kind.method("addAll", kind.arrayType());
        var a = kind.a();
        var b = kind.b();
        var input = kind.array(a, b);
        var tail = kind.array(b, a);
        kind.assertContents(add.invoke(null, null, a), a);
        kind.assertContents(prepend.invoke(null, null, b), b);
        kind.assertContents(add.invoke(null, input, b), a, b, b);
        kind.assertContents(prepend.invoke(null, input, a), a, a, b);
        kind.assertContents(concat.invoke(null, input, tail), a, b, b, a);
        assertNull(concat.invoke(null, null, null));
        var left = concat.invoke(null, input, null);
        var right = concat.invoke(null, null, input);
        assertNotSame(input, left);
        assertNotSame(input, right);
        kind.assertContents(left, a, b);
        kind.assertContents(right, a, b);
        kind.assertContents(input, a, b);
        kind.assertContents(tail, b, a);
    }

    @ParameterizedTest
    @MethodSource("arrays")
    void insertionAcceptsBothBoundariesAndCopiesEvenWithoutElements(Kind kind) throws ReflectiveOperationException {
        var insert = kind.method("insert", int.class, kind.arrayType());
        var a = kind.a();
        var b = kind.b();
        var input = kind.array(a, b);
        var extra = kind.array(b, a);
        assertNull(insert.invoke(null, null, 0, extra));
        kind.assertContents(insert.invoke(null, input, 0, extra), b, a, a, b);
        kind.assertContents(insert.invoke(null, input, 1, extra), a, b, a, b);
        kind.assertContents(insert.invoke(null, input, 2, extra), a, b, b, a);
        for (var values : new Object[]{null, kind.array()}) {
            var result = insert.invoke(null, input, 1, values);
            assertNotSame(input, result);
            kind.assertContents(result, a, b);
        }
        for (int invalid : new int[]{-1, 3}) {
            var error = assertThrows(InvocationTargetException.class, () -> insert.invoke(null, input, invalid, extra));
            assertInstanceOf(IndexOutOfBoundsException.class, error.getCause());
        }
        kind.assertContents(input, a, b);
    }

    @ParameterizedTest
    @MethodSource("arrays")
    void firstMatchHonorsTheStartingOffset(Kind kind) throws ReflectiveOperationException {
        var first = kind.method("indexOf", kind.elementType());
        var from = kind.method("indexOf", kind.elementType(), int.class);
        var contains = kind.method("contains", kind.elementType());
        var a = kind.a();
        var input = kind.array(kind.b(), a, kind.b(), a);
        assertEquals(-1, first.invoke(null, null, a));
        assertEquals(-1, first.invoke(null, kind.array(), a));
        assertEquals(1, first.invoke(null, input, a));
        assertEquals(1, from.invoke(null, input, a, Integer.MIN_VALUE));
        assertEquals(3, from.invoke(null, input, a, 2));
        assertEquals(-1, from.invoke(null, input, a, 4));
        assertEquals(true, contains.invoke(null, input, a));
        assertEquals(false, contains.invoke(null, kind.array(kind.b()), a));
    }

    @ParameterizedTest
    @MethodSource("arrays")
    void matchingPositionsAreAbsoluteAndEndExclusive(Kind kind) throws ReflectiveOperationException {
        var all = kind.method("indexesOf", kind.elementType());
        var from = kind.method("indexesOf", kind.elementType(), int.class);
        var range = kind.method("indexesOf", kind.elementType(), int.class, int.class);
        var a = kind.a();
        var input = kind.array(a, kind.b(), a, a);
        var matches = new BitSet();
        matches.set(0);
        matches.set(2);
        matches.set(3);
        assertEquals(new BitSet(), all.invoke(null, null, a));
        assertEquals(new BitSet(), all.invoke(null, kind.array(), a));
        assertEquals(matches, all.invoke(null, input, a));
        assertEquals(matches, range.invoke(null, input, a, -1, Integer.MAX_VALUE));
        matches.clear(0);
        assertEquals(matches, from.invoke(null, input, a, 1));
        matches.clear(3);
        assertEquals(matches, range.invoke(null, input, a, 2, 3));
        assertEquals(new BitSet(), range.invoke(null, input, a, 2, 2));
        var error = assertThrows(InvocationTargetException.class, () -> range.invoke(null, input, a, 2, 1));
        assertInstanceOf(IllegalArgumentException.class, error.getCause());
    }

    @ParameterizedTest
    @MethodSource("arrays")
    void removalDistinguishesOneIndexOneMatchAndAllMatches(Kind kind) throws ReflectiveOperationException {
        var byIndex = kind.method("removeByIndex", int.class);
        var first = kind.method("removeElement", kind.elementType());
        var all = kind.method("removeAllAppearance", kind.elementType());
        var a = kind.a();
        var b = kind.b();
        var input = kind.array(a, b, a, b, a);
        assertNull(byIndex.invoke(null, null, 0));
        assertNull(first.invoke(null, null, a));
        assertNull(all.invoke(null, null, a));
        kind.assertContents(byIndex.invoke(null, input, 2), a, b, b, a);
        kind.assertContents(byIndex.invoke(null, input, 4), a, b, a, b);
        kind.assertContents(first.invoke(null, input, a), b, a, b, a);
        kind.assertContents(all.invoke(null, input, a), b, b);
        var absent = kind.array(b);
        var copy = first.invoke(null, absent, a);
        assertNotSame(absent, copy);
        kind.assertContents(copy, b);
        kind.assertContents(input, a, b, a, b, a);
    }

    @ParameterizedTest
    @MethodSource("arrays")
    void removalConsumesEachRequestedOccurrenceAtMostOnce(Kind kind) throws ReflectiveOperationException {
        var remove = kind.method("removeElements", kind.arrayType());
        var a = kind.a();
        var b = kind.b();
        var input = kind.array(a, b, a, b, a, b);
        var targets = kind.array(b, a, a);
        assertNull(remove.invoke(null, null, targets));
        kind.assertContents(remove.invoke(null, kind.array(), targets));
        for (var values : new Object[]{null, kind.array()}) {
            var copy = remove.invoke(null, input, values);
            assertNotSame(input, copy);
            kind.assertContents(copy, a, b, a, b, a, b);
        }
        kind.assertContents(remove.invoke(null, input, targets), b, a, b);
        kind.assertContents(remove.invoke(null, kind.array(a, b), targets));
        kind.assertContents(input, a, b, a, b, a, b);
        kind.assertContents(targets, b, a, a);
    }

    @ParameterizedTest
    @MethodSource("arrays")
    void genericNewInstanceUsesTheReferenceTypeOfEachClassToken(Kind kind) {
        Object[] result = ArrayUtils.newInstance(kind.component(), 3);
        assertEquals(kind.a().getClass().arrayType(), result.getClass());
        assertArrayEquals(new Object[3], result);
        result[0] = kind.a();
        assertEquals(kind.a(), result[0]);
    }

    @Test
    void genericNewInstanceBoxesPrimitivesButPreservesArrayComponentsAndRejectsVoid() {
        Integer[] values = ArrayUtils.newInstance(int.class, 0);
        assertEquals(Integer[].class, values.getClass());
        int[][] rows = ArrayUtils.newInstance(int[].class, 2);
        assertArrayEquals(new int[2][], rows);
        assertThrows(IllegalArgumentException.class, () -> ArrayUtils.newInstance(void.class, 0));
        assertThrows(NegativeArraySizeException.class, () -> ArrayUtils.newInstance(int.class, -1));
    }

    @Test
    void growingAnArrayChecksTheNewLengthBeforeAllocation() {
        assertEquals(Integer.MAX_VALUE, ArrayUtils.combinedLength(Integer.MAX_VALUE - 1, 1));
        assertThrows(ArithmeticException.class, () -> ArrayUtils.combinedLength(Integer.MAX_VALUE, 1));
        assertThrows(ArithmeticException.class, () -> ArrayUtils.combinedLength(1 << 30, 1 << 30));
    }

    @Test
    void runtimeTypeAndBoundsAreCheckedBeforeAccess() {
        var matrix = ArrayUtils.newInstance(String[].class, 2);
        assertEquals(String[][].class, matrix.getClass());
        assertEquals(2, ArrayUtils.getLength(matrix));
        assertEquals(0, ArrayUtils.getLength(null));
        assertTrue(ArrayUtils.isArray(matrix));
        assertFalse(ArrayUtils.isArray("abc"));
        assertFalse(ArrayUtils.isArray(null));
        assertTrue(ArrayUtils.isValidIndex(matrix, 0));
        assertFalse(ArrayUtils.isNotValidIndex(matrix, 1));
        assertTrue(ArrayUtils.isNotValidIndex(matrix, -1));
        assertTrue(ArrayUtils.isNotValidIndex(matrix, 2));
        assertFalse(ArrayUtils.isValidIndex(null, 0));
        assertFalse(ArrayUtils.isValidIndex(null, -1));
        assertTrue(ArrayUtils.isNotValidIndex(null, -1));
        for (int index : new int[]{-1, 0, Integer.MAX_VALUE}) {
            assertThrows(IllegalArgumentException.class, () -> ArrayUtils.isValidIndex("abc", index));
            assertThrows(IllegalArgumentException.class, () -> ArrayUtils.isNotValidIndex("abc", index));
        }
        assertThrows(IllegalArgumentException.class, () -> ArrayUtils.add((String[]) null, null));
        assertThrows(NullPointerException.class, () -> ArrayUtils.newInstance(null, 1));
        assertThrows(NegativeArraySizeException.class, () -> ArrayUtils.newInstance(String.class, -1));
    }

    @Test
    void copySupportsOverlappingRangesAndRejectsNonArraysBeforeAllocation() {
        var input = new int[]{1, 2, 3, 4};
        assertSame(input, ArrayUtils.arraycopy(input, 0, input, 1, 3));
        assertArrayEquals(new int[]{1, 1, 2, 3}, input);
        assertThrows(ArrayStoreException.class, () ->
            ArrayUtils.arraycopy("abc", 0, 0, 1, size -> fail("unexpected allocation")));
    }
}

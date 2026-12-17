package io.github.piscescup.pcommon.util;

import io.github.piscescup.pcommon.contract.IntBuilder;
import io.github.piscescup.pcommon.lang.pair.Pair;
import org.junit.jupiter.api.Test;

import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.*;

class CompareUtilsTest {
    @Test
    void comparesPrimitiveExtremesAndFloatingPointSpecialValuesWithoutSubtraction() {
        assertTrue(CompareUtils.createCompareBuilder().compareByte(Byte.MIN_VALUE, Byte.MAX_VALUE).buildAsInt() < 0);
        assertTrue(CompareUtils.createCompareBuilder().compareShort(Short.MAX_VALUE, Short.MIN_VALUE).buildAsInt() > 0);
        assertTrue(CompareUtils.createCompareBuilder().compareInt(Integer.MIN_VALUE, Integer.MAX_VALUE).buildAsInt() < 0);
        assertTrue(CompareUtils.createCompareBuilder().compareLong(Long.MAX_VALUE, Long.MIN_VALUE).buildAsInt() > 0);
        assertTrue(CompareUtils.createCompareBuilder().compareFloat(-0f, 0f).buildAsInt() < 0);
        assertTrue(CompareUtils.createCompareBuilder().compareDouble(Double.NaN, Double.POSITIVE_INFINITY).buildAsInt() > 0);
        assertTrue(CompareUtils.createCompareBuilder().compareBoolean(false, true).buildAsInt() < 0);
        assertTrue(CompareUtils.createCompareBuilder().compareChar('b', 'a').buildAsInt() > 0);
    }

    @Test
    void arrayComparisonsContinueUntilTheFirstDifferenceAndThenStop() {
        var builder = CompareUtils.CompareBuilder.create()
            .compareBooleanArray(new boolean[]{true}, new boolean[]{true})
            .compareByteArray(null, null)
            .compareCharArray("ab".toCharArray(), "ab".toCharArray())
            .compareShortArray(new short[0], new short[0])
            .compareIntArray(new int[]{1}, new int[]{1})
            .compareLongArray(new long[]{2}, new long[]{2})
            .compareDoubleArray(new double[]{Double.NaN}, new double[]{Double.NaN});
        assertEquals(0, builder.buildAsInt());
        builder.compareFloatArray(new float[]{1, -0f}, new float[]{1, 0f});
        assertTrue(builder.buildAsInt() < 0);
        builder.compareBoolean(true, false)
            .compareByte((byte) 1, (byte) 0)
            .compareShort((short) 1, (short) 0)
            .compareChar('b', 'a')
            .compareInt(Integer.MAX_VALUE, Integer.MIN_VALUE)
            .compareLong(1, 0)
            .compareFloat(1f, 0f)
            .compareDouble(1d, 0d)
            .compareBooleanArray(new boolean[]{true}, null)
            .compareByteArray(new byte[]{1}, null)
            .compareShortArray(new short[]{1}, null)
            .compareCharArray(new char[]{'x'}, null)
            .compareIntArray(new int[]{1}, null)
            .compareLongArray(new long[]{5, 6}, new long[]{5})
            .compareFloatArray(new float[]{1f}, null)
            .compareDoubleArray(new double[]{1d}, null);
        assertTrue(builder.executeCompare() < 0);
    }

    @Test
    void builderAndPairUseTheSameOrdering() {
        Pair<String, Integer> left = Pair.of("a", null);
        Pair<String, Integer> right = Pair.of("a", 1);
        IntBuilder builder = CompareUtils.createCompareBuilder()
            .compare(left.getLeft(), right.getLeft())
            .tryCompare(left.getRight(), right.getRight());
        assertEquals(left.compareTo(right), builder.buildAsInt());
        assertEquals(-1, builder.boxed().build());
    }

    @Test
    void respectsCustomOrderingAndStopsOnTheFirstDifference() {
        int result = CompareUtils.createCompareBuilder()
            .tryCompare(1, 2, Comparator.reverseOrder())
            .tryCompare(new Object(), new Object())
            .executeCompare();
        assertTrue(result > 0);
    }

    @Test
    void rejectsMissingAndIncompatibleNaturalOrderings() {
        var builder = CompareUtils.createCompareBuilder();
        assertThrows(IllegalArgumentException.class, () -> builder.tryCompare(new Object(), new Object()));
        assertThrows(ClassCastException.class, () -> builder.tryCompare("x", 1));
    }

    @Test
    void supportsTypesWithoutNaturalOrderingWhenAComparatorIsProvided() {
        record Box(int value) {
        }
        var low = new Box(1);
        var high = new Box(2);
        var order = Comparator.comparingInt(Box::value);
        assertTrue(CompareUtils.createCompareBuilder().compare(low, high, order).buildAsInt() < 0);
        assertTrue(CompareUtils.createCompareBuilder()
            .compareObjectArray(new Box[]{low}, new Box[]{high}, order.reversed()).buildAsInt() > 0);
        assertThrows(IllegalArgumentException.class, () -> CompareUtils.createCompareBuilder().compare(low, high, null));
    }

    @Test
    void comparesReferenceArraysByElementThenLengthAndShortCircuits() {
        var values = new String[]{"a", "b"};
        assertEquals(0, CompareUtils.createCompareBuilder().compareObjectArray(values, values.clone()).buildAsInt());
        assertTrue(CompareUtils.createCompareBuilder().compareObjectArray(null, values).buildAsInt() < 0);
        assertTrue(CompareUtils.createCompareBuilder().compareObjectArray(new String[]{"a"}, values).buildAsInt() < 0);
        assertTrue(CompareUtils.createCompareBuilder()
            .compareObjectArray(new String[]{"a", null}, values).buildAsInt() < 0);
        assertTrue(CompareUtils.createCompareBuilder()
            .compareObjectArray(new String[]{"a", null}, values, Comparator.nullsLast(String::compareTo))
            .compareObjectArray(values, new String[]{"z"}, (a, b) -> fail("Unexpected comparison"))
            .compareObjectArray(null, values)
            .buildAsInt() > 0);
    }
}

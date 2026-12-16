package io.github.piscescup.pcommon.lang.compare;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.DoubleAccumulator;
import java.util.concurrent.atomic.DoubleAdder;

import static io.github.piscescup.pcommon.lang.compare.CommonComparators.*;
import static org.junit.jupiter.api.Assertions.*;

class CommonComparatorsTest {
    @Test
    void naturalOrderingHandlesPrefixesMixedTokensAndEqualLengthNumbers() {
        assertTrue(NATURAL_STRING.compare("part12", "part") > 0);
        assertTrue(NATURAL_STRING.compare("part", "part12") < 0);
        assertTrue(NATURAL_STRING.compare("part9", "partA") < 0);
        assertTrue(NATURAL_STRING.compare("part27", "part23") > 0);
        assertTrue(NATURAL_STRING.compare("part023", "part27") < 0);
    }

    @Test
    void ordersMultipleNumericRunsWithoutOverflow() {
        var names = Arrays.asList("v10", "v2.11", "v2.3", "v02", "v2", "v0", "v00", null, "v");
        names.sort(NATURAL_STRING);
        assertEquals(Arrays.asList(null, "v", "v0", "v00", "v2", "v2.3", "v2.11", "v02", "v10"), names);
        assertTrue(NATURAL_STRING.compare("file" + "9".repeat(1000), "file1" + "0".repeat(1000)) < 0);
    }

    @Test
    void comparesLongZeroRunsBeforeLookingAtTheNextNumber() {
        String zeros = "0".repeat(8192);
        var values = List.of("0", zeros, "1", zeros + "1a2", zeros + "1a10", "2",
                "9".repeat(8192), "1" + zeros);
        String upper = Character.toString(0x10400);
        String lower = Character.toString(0x10428);
        for (int i = 0; i < values.size(); i++) {
            for (int j = 0; j < values.size(); j++) {
                int compared = NATURAL_STRING_IGNORE_CASE.compare(upper + values.get(i), lower + values.get(j));
                assertEquals(Integer.compare(i, j), Integer.signum(compared), "indices " + i + ", " + j);
            }
        }
    }

    @Test
    void supportsCaseInsensitiveNamesAndSupplementaryCharacters() {
        assertNotEquals(0, NATURAL_STRING.compare("Abc", "abc"));
        assertEquals(0, NATURAL_STRING_IGNORE_CASE.compare("Input2", "input2"));
        assertTrue(NATURAL_STRING_IGNORE_CASE.compare("item2", "ITEM10") < 0);
        assertEquals(0, STRING_LENGTH.compare(Character.toString(0x10400), "a"));
        assertTrue(STRING_LENGTH.compare(null, "") < 0);
    }

    @Test
    void ordersMixedNumbersWithoutRoundingLargeIntegers() {
        assertTrue(NUMBER.compare(9_007_199_254_740_993L, 9_007_199_254_740_992d) > 0);
        assertEquals(0, NUMBER.compare(0.1f, new BigDecimal("0.10")));
        assertEquals(0, NUMBER.compare(-0.0d, 0));
        assertEquals(0, NUMBER.compare(Float.NaN, Double.NaN));
        List<Number> ordered = Arrays.asList(null, Float.NEGATIVE_INFINITY, -1L, 0, 1.5d,
                BigInteger.TEN.pow(500), Double.POSITIVE_INFINITY, Double.NaN);
        for (int i = 0; i < ordered.size(); i++) {
            for (int j = 0; j < ordered.size(); j++) {
                assertEquals(Integer.compare(i, j), Integer.signum(NUMBER.compare(ordered.get(i), ordered.get(j))));
            }
        }
    }

    @Test
    void comparesFloatingAccumulatorsLikeTheirValues() {
        for (double value : new double[]{Double.NEGATIVE_INFINITY, -0.0, 0.25, Double.POSITIVE_INFINITY, Double.NaN}) {
            var adder = new DoubleAdder();
            adder.add(value);
            var accumulator = new DoubleAccumulator((left, right) -> right, 0);
            accumulator.accumulate(value);
            for (Number number : List.of(adder, accumulator)) {
                assertEquals(0, NUMBER.compare(number, value));
                assertEquals(0, NUMBER.compare(value, number));
                assertEquals(NUMBER.compare(value, 0), NUMBER.compare(number, 0));
                assertEquals(NUMBER.compare(0, value), NUMBER.compare(0, number));
            }
        }
    }

    @Test
    void readsAnAccumulatorOnlyOncePerComparison() {
        var changing = new DoubleAdder() {
            @Override
            public double sum() {
                return sumThenReset();
            }
        };
        changing.add(1);
        assertEquals(0, NUMBER.compare(changing, 1));
    }
}

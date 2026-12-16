package io.github.piscescup.pcommon.lang.number;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.*;

class NumberUtilsTest {
    @Test
    void parsesSignedValuesInTheSpecifiedBase() {
        assertEquals(-255, NumberUtils.parseInt("-ff", 16).orElseThrow());
        assertEquals(42L, NumberUtils.parseLong("+101010", 2).orElseThrow());
        assertEquals(Long.MIN_VALUE, NumberUtils.parseLong("-9223372036854775808").orElseThrow());
        assertEquals(Integer.MAX_VALUE, NumberUtils.parseInt("2147483647").orElseThrow());
    }

    @Test
    void checksTheFirstUnrepresentableIntegerInEverySupportedRadix() {
        var intLimit = BigInteger.ONE.shiftLeft(31);
        var longLimit = BigInteger.ONE.shiftLeft(63);
        for (int radix = Character.MIN_RADIX; radix <= Character.MAX_RADIX; radix++) {
            String label = "radix " + radix;
            assertEquals(Integer.MAX_VALUE, NumberUtils.parseInt(
                    intLimit.subtract(BigInteger.ONE).toString(radix), radix).orElseThrow(), label);
            assertEquals(Integer.MIN_VALUE, NumberUtils.parseInt(
                    intLimit.negate().toString(radix), radix).orElseThrow(), label);
            assertTrue(NumberUtils.parseInt(intLimit.toString(radix), radix).isEmpty(), label);
            assertTrue(NumberUtils.parseInt(intLimit.negate().subtract(BigInteger.ONE).toString(radix), radix)
                    .isEmpty(), label);

            assertEquals(Long.MAX_VALUE, NumberUtils.parseLong(
                    longLimit.subtract(BigInteger.ONE).toString(radix), radix).orElseThrow(), label);
            assertEquals(Long.MIN_VALUE, NumberUtils.parseLong(
                    longLimit.negate().toString(radix), radix).orElseThrow(), label);
            assertTrue(NumberUtils.parseLong(longLimit.toString(radix), radix).isEmpty(), label);
            assertTrue(NumberUtils.parseLong(longLimit.negate().subtract(BigInteger.ONE).toString(radix), radix)
                    .isEmpty(), label);
        }
    }

    @Test
    void distinguishesInvalidInputFromInvalidRadix() {
        assertTrue(NumberUtils.parseInt("2147483648").isEmpty());
        assertTrue(NumberUtils.parseLong("9223372036854775808").isEmpty());
        assertTrue(NumberUtils.parseInt(null).isEmpty());
        assertTrue(NumberUtils.parseInt("").isEmpty());
        assertTrue(NumberUtils.parseLong(null).isEmpty());
        assertTrue(NumberUtils.parseLong("").isEmpty());
        assertTrue(NumberUtils.parseLong(" 12").isEmpty());
        assertTrue(NumberUtils.parseInt("2", 2).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.parseLong("0", 1));
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.parseInt(null, 37));
    }

    @Test
    void retainsDecimalPrecisionAndRejectsNonFiniteValues() {
        assertEquals(BigDecimal.valueOf(Byte.MIN_VALUE), NumberUtils.toBigDecimal(Byte.MIN_VALUE));
        assertEquals(BigDecimal.valueOf(Short.MAX_VALUE), NumberUtils.toBigDecimal(Short.MAX_VALUE));
        var large = BigInteger.TEN.pow(400);
        assertEquals(new BigDecimal(large), NumberUtils.toBigDecimal(large));
        assertEquals(new BigDecimal("0.1"), NumberUtils.toBigDecimal(0.1f));
        assertThrows(NumberFormatException.class, () -> NumberUtils.toBigDecimal(Double.POSITIVE_INFINITY));
        assertThrows(NullPointerException.class, () -> NumberUtils.toBigDecimal(null));
    }
}

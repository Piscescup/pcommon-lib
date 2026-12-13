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
    void distinguishesInvalidInputFromInvalidRadix() {
        assertTrue(NumberUtils.parseInt("2147483648").isEmpty());
        assertTrue(NumberUtils.parseLong("9223372036854775808").isEmpty());
        assertTrue(NumberUtils.parseInt(null).isEmpty());
        assertTrue(NumberUtils.parseLong(" 12").isEmpty());
        assertTrue(NumberUtils.parseInt("2", 2).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.parseLong("0", 1));
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.parseInt(null, 37));
    }

    @Test
    void retainsDecimalPrecisionAndRejectsNonFiniteValues() {
        var large = BigInteger.TEN.pow(400);
        assertEquals(new BigDecimal(large), NumberUtils.toBigDecimal(large));
        assertEquals(new BigDecimal("0.1"), NumberUtils.toBigDecimal(0.1f));
        assertThrows(NumberFormatException.class, () -> NumberUtils.toBigDecimal(Double.POSITIVE_INFINITY));
        assertThrows(NullPointerException.class, () -> NumberUtils.toBigDecimal(null));
    }
}

package io.github.piscescup.pcommon.io.size;

import io.github.piscescup.pcommon.lang.range.Range;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class DataSizeTest {
    @ParameterizedTest
    @EnumSource(DataUnit.class)
    void parsesEverySymbolAndChecksTheLargestWholeMultiple(DataUnit unit) {
        long factor = unit.bytes();
        long amount = Long.MAX_VALUE / factor;
        var size = DataSize.of(amount, unit);
        assertEquals(amount * factor, size.bytes());
        assertEquals(amount, size.to(unit));
        assertEquals(unit, DataUnit.fromSymbol(unit.symbol()));
        assertEquals(size, DataSize.parse(amount + unit.symbol()));
        assertEquals(size, DataSize.parse(size.toString()));
        if (unit != DataUnit.BYTE) {
            assertThrows(ArithmeticException.class, () -> DataSize.of(amount + 1, unit));
        }
    }

    @Test
    void distinguishesDecimalAndBinaryUnitsAndConvertsWholeCounts() {
        assertEquals(1_000, DataSize.ofKilobytes(1).toBytes());
        assertEquals(1_024, DataSize.ofKibibytes(1).toBytes());
        assertEquals(1_000, DataSize.ofMegabytes(1).toKilobytes());
        assertEquals(1_024, DataSize.ofMebibytes(1).toKibibytes());
        assertEquals(1_000, DataSize.ofGigabytes(1).toMegabytes());
        assertEquals(1_024, DataSize.ofGibibytes(1).toMebibytes());
        assertEquals(1_000, DataSize.ofTerabytes(1).toGigabytes());
        assertEquals(1_024, DataSize.ofTebibytes(1).toGibibytes());
        assertEquals(1_000, DataSize.of(1, DataUnit.PETABYTE).toTerabytes());
        assertEquals(1_024, DataSize.of(1, DataUnit.PEBIBYTE).toTebibytes());
        assertEquals(0, DataSize.ofBytes(999).toKilobytes());
        assertEquals(1, DataSize.ofBytes(2047).toKibibytes());
    }

    @Test
    void parsesOnlyQuantitiesThatRepresentAWholeNumberOfBytes() {
        assertEquals(1_500_000_000L, DataSize.parse("  1.5GB  ").toBytes());
        assertEquals(1536, DataSize.parse("1.50 KiB").toBytes());
        assertEquals(512, DataSize.parse(new StringBuilder("0.5\tKiB")).toBytes());
        assertEquals(1, DataSize.parse("0.000000000000000001 EB").toBytes());
        assertEquals(Long.MAX_VALUE, DataSize.parse("9223372036854775.807 KB").toBytes());
        assertEquals(DataSize.ZERO, DataSize.parse("0.0 TiB"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "5", "B", "-1 MB", "+5 B", "1e2 B", ".1MB", "1. KB", "3.3B",
        "1.1 KiB", "1mb", "1Mb", "2 XB", "1024 bytes", "1 KB 1 B", "9223372036854775808 B"})
    void rejectsMalformedNegativeFractionalOrOverflowingInput(String text) {
        assertThrows(IllegalArgumentException.class, () -> DataSize.parse(text));
    }

    @Test
    void calculatesExactSizesAndWorksWithRanges() {
        var size = DataSize.ofBytes(1536);
        assertEquals(size, DataSize.ofKibibytes(1).plus(DataSize.ofBytes(512)));
        assertEquals(DataSize.ofBytes(512), size.minus(DataSize.ofKibibytes(1)));
        assertEquals(DataSize.ofKibibytes(3), size.multipliedBy(2));
        assertEquals(DataSize.ZERO, size.multipliedBy(0));
        assertEquals(DataSize.ofBytes(307), size.dividedBy(5));
        assertTrue(Range.closedOpen(DataSize.ZERO, DataSize.ofKibibytes(2)).contains(size));
        assertEquals(size, Stream.of(DataSize.ZERO, size).max(DataSize::compareTo).orElseThrow());
    }

    @Test
    void disallowsNegativeCountsAndOverflow() {
        var max = DataSize.ofBytes(Long.MAX_VALUE);
        var one = DataSize.ofBytes(1);
        assertThrows(IllegalArgumentException.class, () -> new DataSize(-1));
        assertThrows(IllegalArgumentException.class, () -> DataSize.ofGibibytes(Long.MIN_VALUE));
        assertThrows(IllegalArgumentException.class, () -> one.minus(max));
        assertThrows(IllegalArgumentException.class, () -> DataSize.ZERO.multipliedBy(-1));
        assertThrows(IllegalArgumentException.class, () -> max.dividedBy(0));
        assertThrows(IllegalArgumentException.class, () -> max.dividedBy(-2));
        assertThrows(ArithmeticException.class, () -> max.plus(one));
        assertThrows(ArithmeticException.class, () -> max.multipliedBy(2));
        assertThrows(NullPointerException.class, () -> DataSize.parse(null));
        assertThrows(NullPointerException.class, () -> DataUnit.fromSymbol(null));
        assertThrows(NullPointerException.class, () -> DataSize.of(1, null));
        assertThrows(NullPointerException.class, () -> one.to(null));
    }
}

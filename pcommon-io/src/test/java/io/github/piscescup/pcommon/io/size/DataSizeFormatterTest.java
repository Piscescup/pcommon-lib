package io.github.piscescup.pcommon.io.size;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DataSizeFormatterTest {
    @Test
    void usesWholeBytesAndFixedPrecisionAboveTheFirstUnit() {
        var binary = DataSizeFormatter.binary();
        assertEquals("0 B", binary.format(DataSize.ZERO));
        assertEquals("1023 B", binary.format(DataSize.ofBytes(1023)));
        assertEquals("1.00 KiB", binary.format(DataSize.ofKibibytes(1)));
        assertEquals("1.50 KiB", binary.format(DataSize.ofBytes(1536)));
        assertEquals("1.00 MB", DataSizeFormatter.decimal().format(DataSize.ofMegabytes(1)));
        assertEquals("9.22 EB", DataSizeFormatter.decimal().format(DataSize.ofBytes(Long.MAX_VALUE)));
        assertEquals("8.00 EiB", binary.format(DataSize.ofBytes(Long.MAX_VALUE)));
        assertThrows(NullPointerException.class, () -> binary.format(null));
    }

    @Test
    void roundsHalfUpAndPromotesAtUnitBoundaries() {
        var decimal = DataSizeFormatter.decimal();
        assertEquals("1.01 KB", decimal.format(DataSize.ofBytes(1005)));
        assertEquals("999.99 KB", decimal.format(DataSize.ofBytes(999_994)));
        assertEquals("1.00 MB", decimal.format(DataSize.ofBytes(999_995)));
        assertEquals("1.00 MiB", DataSizeFormatter.binary().format(DataSize.ofBytes(1_048_575)));
    }

    @Test
    void validatesPrecisionAndSnapshotsTheBuilder() {
        var builder = DataSizeFormatter.builder().decimal().precision(1);
        var decimal = builder.build();
        var binary = builder.binary().precision(0).build();
        assertEquals("1.5 KB", decimal.format(DataSize.ofBytes(1536)));
        assertEquals("2 KiB", binary.format(DataSize.ofBytes(1536)));
        assertEquals("1.000000000000000001 EB",
            builder.decimal().precision(18).build().format(DataSize.ofBytes(1_000_000_000_000_000_001L)));
        assertThrows(IllegalArgumentException.class, () -> builder.precision(-1));
        assertThrows(IllegalArgumentException.class, () -> builder.precision(19));
    }
}

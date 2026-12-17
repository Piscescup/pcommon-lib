package io.github.piscescup.pcommon.io.size;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static io.github.piscescup.pcommon.io.size.DataUnit.*;
import static java.util.Objects.requireNonNull;

/**
 * Immutable, locale-independent formatting for display. Bytes are printed
 * as integers. Larger units use a fixed number of decimal places, rounded
 * half up. Use {@link DataSize#toString()} for an exact representation.
 *
 * <pre>{@code
 * DataSizeFormatter.binary().format(DataSize.ofBytes(1536));  // 1.50 KiB
 * DataSizeFormatter.builder().decimal().precision(1).build()
 *         .format(DataSize.ofBytes(1536));                     // 1.5 KB
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DataSizeFormatter {
    private static final DataUnit[] DECIMAL = {BYTE, KILOBYTE, MEGABYTE, GIGABYTE, TERABYTE, PETABYTE, EXABYTE};
    private static final DataUnit[] BINARY = {BYTE, KIBIBYTE, MEBIBYTE, GIBIBYTE, TEBIBYTE, PEBIBYTE, EXBIBYTE};
    private final DataUnit[] units;
    private final int precision;

    private DataSizeFormatter(DataUnit[] units, int precision) {
        this.units = units;
        this.precision = precision;
    }

    /**
     * {@return a binary formatter with two decimal places}
     */
    public static DataSizeFormatter binary() {
        return builder().build();
    }

    /**
     * {@return a decimal formatter with two decimal places}
     */
    public static DataSizeFormatter decimal() {
        return builder().decimal().build();
    }

    /**
     * {@return a new builder defaulting to binary units and two decimal places}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Chooses the largest applicable unit, promoting a rounded value that
     * reaches the next unit. For example, 999,999 bytes at two decimal
     * places in decimal units is {@code 1.00 MB}.
     *
     * @param size the size to display
     * @return the formatted quantity and unit separated by one space
     * @throws NullPointerException if the size is null
     */
    public String format(DataSize size) {
        long bytes = requireNonNull(size, "size").toBytes();
        if (bytes < units[1].bytes()) return size.toString();
        int index = 1;
        while (index + 1 < units.length && bytes >= units[index + 1].bytes()) index++;
        BigDecimal value = inUnit(bytes, units[index]);
        if (index + 1 < units.length && value.compareTo(BigDecimal.valueOf(units[1].bytes())) >= 0) {
            value = inUnit(bytes, units[++index]);
        }
        return value.toPlainString() + " " + units[index].symbol();
    }

    private BigDecimal inUnit(long bytes, DataUnit unit) {
        return BigDecimal.valueOf(bytes).divide(BigDecimal.valueOf(unit.bytes()), precision, RoundingMode.HALF_UP);
    }

    /**
     * Configures independent formatters. Changing the builder leaves
     * previously built formatters unchanged.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private DataUnit[] units = BINARY;
        private int precision = 2;

        private Builder() {
        }

        /**
         * {@return this builder configured for powers of 1024}
         */
        public Builder binary() {
            units = BINARY;
            return this;
        }

        /**
         * {@return this builder configured for powers of 1000}
         */
        public Builder decimal() {
            units = DECIMAL;
            return this;
        }

        /**
         * Sets the number of decimal places for units larger than one byte.
         *
         * @param precision the number of places from 0 to 18
         * @return this builder
         * @throws IllegalArgumentException if the precision is out of range
         */
        public Builder precision(int precision) {
            if (precision < 0 || precision > 18) {
                throw new IllegalArgumentException("Precision must be between 0 and 18");
            }
            this.precision = precision;
            return this;
        }

        /**
         * {@return a formatter with the current settings}
         */
        public DataSizeFormatter build() {
            return new DataSizeFormatter(units, precision);
        }
    }
}

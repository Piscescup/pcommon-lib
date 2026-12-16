package io.github.piscescup.pcommon.io.size;

import static java.util.Objects.requireNonNull;

/**
 * Decimal (powers of 1000) and binary (powers of 1024) byte units.
 * All factors are exact and fit in a signed long.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum DataUnit {
    /**
     * One byte.
     */
    BYTE("B", 1),
    /**
     * One thousand bytes.
     */
    KILOBYTE("KB", 1_000L),
    /**
     * One million bytes.
     */
    MEGABYTE("MB", 1_000_000L),
    /**
     * One billion bytes.
     */
    GIGABYTE("GB", 1_000_000_000L),
    /**
     * Ten to the twelfth bytes.
     */
    TERABYTE("TB", 1_000_000_000_000L),
    /**
     * Ten to the fifteenth bytes.
     */
    PETABYTE("PB", 1_000_000_000_000_000L),
    /**
     * Ten to the eighteenth bytes.
     */
    EXABYTE("EB", 1_000_000_000_000_000_000L),
    /**
     * Two to the tenth bytes.
     */
    KIBIBYTE("KiB", 1L << 10),
    /**
     * Two to the twentieth bytes.
     */
    MEBIBYTE("MiB", 1L << 20),
    /**
     * Two to the thirtieth bytes.
     */
    GIBIBYTE("GiB", 1L << 30),
    /**
     * Two to the fortieth bytes.
     */
    TEBIBYTE("TiB", 1L << 40),
    /**
     * Two to the fiftieth bytes.
     */
    PEBIBYTE("PiB", 1L << 50),
    /**
     * Two to the sixtieth bytes.
     */
    EXBIBYTE("EiB", 1L << 60);

    private final String symbol;
    private final long bytes;

    DataUnit(String symbol, long bytes) {
        this.symbol = symbol;
        this.bytes = bytes;
    }

    /**
     * {@return the unit symbol, such as {@code MB} or {@code MiB}}
     */
    public String symbol() {
        return symbol;
    }

    /**
     * {@return the number of bytes in one unit}
     */
    public long bytes() {
        return bytes;
    }

    /**
     * Looks up an exact, case-sensitive byte unit symbol.
     *
     * @param symbol the symbol without surrounding whitespace
     * @return the matching unit
     * @throws IllegalArgumentException if the symbol is unknown
     * @throws NullPointerException     if the symbol is null
     */
    public static DataUnit fromSymbol(String symbol) {
        requireNonNull(symbol, "symbol");
        for (DataUnit unit : values()) {
            if (unit.symbol.equals(symbol)) return unit;
        }
        throw new IllegalArgumentException("Unknown data unit " + symbol);
    }
}

package io.github.piscescup.pcommon.io.size;

import java.math.BigDecimal;
import java.util.regex.Pattern;

import static java.util.Objects.requireNonNull;

/**
 * A nonnegative, whole number of bytes. Arithmetic and parsing never wrap
 * on overflow. Conversion to larger units discards only the remainder.
 *
 * <pre>{@code
 * DataSize.parse("1.5 KB").toBytes();   // 1500
 * DataSize.parse("1.5 KiB").toBytes();  // 1536
 * DataSize.ofMebibytes(2).minus(DataSize.ofKibibytes(1)).toKibibytes(); // 2047
 * }</pre>
 *
 * @param bytes the exact number of bytes
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record DataSize(long bytes) implements Comparable<DataSize> {
    /**
     * A size of zero bytes.
     */
    public static final DataSize ZERO = new DataSize(0);
    private static final Pattern SIZE = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)\\s*([a-zA-Z]+)");

    /**
     * Creates a size from its byte count.
     *
     * @param bytes the exact number of bytes
     * @throws IllegalArgumentException if the count is negative
     */
    public DataSize {
        if (bytes < 0) throw new IllegalArgumentException("Byte count must be nonnegative");
    }

    /**
     * Creates a size from a whole number of units.
     *
     * @param amount the nonnegative unit count
     * @param unit   the size of each unit
     * @return the exact data size
     * @throws IllegalArgumentException if the amount is negative
     * @throws ArithmeticException      if the byte count exceeds {@link Long#MAX_VALUE}
     */
    public static DataSize of(long amount, DataUnit unit) {
        requireNonNull(unit, "unit");
        if (amount < 0) throw new IllegalArgumentException("Amount must be nonnegative");
        return ofBytes(Math.multiplyExact(amount, unit.bytes()));
    }

    /**
     * {@return the size of the given number of bytes}
     *
     * @param bytes the byte count
     * @throws IllegalArgumentException if the count is negative
     */
    public static DataSize ofBytes(long bytes) {
        return bytes == 0 ? ZERO : new DataSize(bytes);
    }

    /**
     * {@return the size in kilobytes (1000 bytes each)}
     *
     * @param amount the number of kilobytes
     * @throws IllegalArgumentException if the amount is negative
     * @throws ArithmeticException      on overflow
     */
    public static DataSize ofKilobytes(long amount) {
        return of(amount, DataUnit.KILOBYTE);
    }

    /**
     * {@return the size in megabytes (1000² bytes each)}
     *
     * @param amount the number of megabytes
     * @throws IllegalArgumentException if the amount is negative
     * @throws ArithmeticException      on overflow
     */
    public static DataSize ofMegabytes(long amount) {
        return of(amount, DataUnit.MEGABYTE);
    }

    /**
     * {@return the size in gigabytes (1000³ bytes each)}
     *
     * @param amount the number of gigabytes
     * @throws IllegalArgumentException if the amount is negative
     * @throws ArithmeticException      on overflow
     */
    public static DataSize ofGigabytes(long amount) {
        return of(amount, DataUnit.GIGABYTE);
    }

    /**
     * {@return the size in terabytes (1000⁴ bytes each)}
     *
     * @param amount the number of terabytes
     * @throws IllegalArgumentException if the amount is negative
     * @throws ArithmeticException      on overflow
     */
    public static DataSize ofTerabytes(long amount) {
        return of(amount, DataUnit.TERABYTE);
    }

    /**
     * {@return the size in kibibytes (1024 bytes each)}
     *
     * @param amount the number of kibibytes
     * @throws IllegalArgumentException if the amount is negative
     * @throws ArithmeticException      on overflow
     */
    public static DataSize ofKibibytes(long amount) {
        return of(amount, DataUnit.KIBIBYTE);
    }

    /**
     * {@return the size in mebibytes (1024² bytes each)}
     *
     * @param amount the number of mebibytes
     * @throws IllegalArgumentException if the amount is negative
     * @throws ArithmeticException      on overflow
     */
    public static DataSize ofMebibytes(long amount) {
        return of(amount, DataUnit.MEBIBYTE);
    }

    /**
     * {@return the size in gibibytes (1024³ bytes each)}
     *
     * @param amount the number of gibibytes
     * @throws IllegalArgumentException if the amount is negative
     * @throws ArithmeticException      on overflow
     */
    public static DataSize ofGibibytes(long amount) {
        return of(amount, DataUnit.GIBIBYTE);
    }

    /**
     * {@return the size in tebibytes (1024⁴ bytes each)}
     *
     * @param amount the number of tebibytes
     * @throws IllegalArgumentException if the amount is negative
     * @throws ArithmeticException      on overflow
     */
    public static DataSize ofTebibytes(long amount) {
        return of(amount, DataUnit.TEBIBYTE);
    }

    /**
     * Parses an unsigned decimal followed by a case-sensitive {@link DataUnit}
     * symbol. Whitespace around the text and between the number and symbol
     * is optional. Fractional quantities must represent a whole number of
     * bytes, so {@code 0.5 KiB} is valid and {@code 0.5 B} is not.
     *
     * @param text the size to parse
     * @return the exact size in bytes
     * @throws IllegalArgumentException if the syntax, unit or resulting byte count is invalid
     * @throws NullPointerException     if the text is null
     */
    public static DataSize parse(CharSequence text) {
        var matcher = SIZE.matcher(requireNonNull(text, "text").toString().strip());
        if (!matcher.matches()) throw new IllegalArgumentException("Expected a number and a byte unit");
        DataUnit unit = DataUnit.fromSymbol(matcher.group(2));
        try {
            BigDecimal amount = new BigDecimal(matcher.group(1));
            return ofBytes(amount.multiply(BigDecimal.valueOf(unit.bytes())).longValueExact());
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Size must fit in a whole, nonnegative byte count", e);
        }
    }

    /**
     * {@return the exact number of bytes}
     */
    public long toBytes() {
        return bytes;
    }

    /**
     * Converts to whole units, rounding down.
     *
     * @param unit the target unit
     * @return the number of complete units
     */
    public long to(DataUnit unit) {
        return bytes / requireNonNull(unit, "unit").bytes();
    }

    /**
     * {@return the number of whole kilobytes}
     */
    public long toKilobytes() {
        return to(DataUnit.KILOBYTE);
    }

    /**
     * {@return the number of whole megabytes}
     */
    public long toMegabytes() {
        return to(DataUnit.MEGABYTE);
    }

    /**
     * {@return the number of whole gigabytes}
     */
    public long toGigabytes() {
        return to(DataUnit.GIGABYTE);
    }

    /**
     * {@return the number of whole terabytes}
     */
    public long toTerabytes() {
        return to(DataUnit.TERABYTE);
    }

    /**
     * {@return the number of whole kibibytes}
     */
    public long toKibibytes() {
        return to(DataUnit.KIBIBYTE);
    }

    /**
     * {@return the number of whole mebibytes}
     */
    public long toMebibytes() {
        return to(DataUnit.MEBIBYTE);
    }

    /**
     * {@return the number of whole gibibytes}
     */
    public long toGibibytes() {
        return to(DataUnit.GIBIBYTE);
    }

    /**
     * {@return the number of whole tebibytes}
     */
    public long toTebibytes() {
        return to(DataUnit.TEBIBYTE);
    }

    /**
     * Adds two sizes.
     *
     * @param other the size to add
     * @return the combined size
     * @throws ArithmeticException on overflow
     */
    public DataSize plus(DataSize other) {
        return ofBytes(Math.addExact(bytes, other.bytes));
    }

    /**
     * Subtracts a size.
     *
     * @param other the size to subtract
     * @return the remaining size
     * @throws IllegalArgumentException if the result would be negative
     */
    public DataSize minus(DataSize other) {
        return ofBytes(bytes - other.bytes);
    }

    /**
     * Multiplies this size by a nonnegative factor.
     *
     * @param factor the multiplier
     * @return the scaled size
     * @throws IllegalArgumentException if the factor is negative
     * @throws ArithmeticException      on overflow
     */
    public DataSize multipliedBy(long factor) {
        if (factor < 0) throw new IllegalArgumentException("Factor must be nonnegative");
        return ofBytes(Math.multiplyExact(bytes, factor));
    }

    /**
     * Divides this size, discarding any fractional byte.
     *
     * @param divisor the positive divisor
     * @return the quotient rounded down to whole bytes
     * @throws IllegalArgumentException if the divisor is not positive
     */
    public DataSize dividedBy(long divisor) {
        if (divisor <= 0) throw new IllegalArgumentException("Divisor must be positive");
        return ofBytes(bytes / divisor);
    }

    @Override
    public int compareTo(DataSize other) {
        return Long.compare(bytes, other.bytes);
    }

    /**
     * {@return an exact byte count accepted by {@link #parse(CharSequence)}}
     */
    @Override
    public String toString() {
        return bytes + " B";
    }
}

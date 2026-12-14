package io.github.piscescup.pcommon.time;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses durations expressed in fixed-length units.
 *
 * <pre>{@code
 * DurationUtils.parse("1h30m");    // PT1H30M
 * DurationUtils.parse("-1.5h");    // PT-1H-30M
 * DurationUtils.parse("1s 2ms");   // PT1.002S
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DurationUtils {
    private static final Pattern PART = Pattern.compile("(\\d++(?:\\.\\d++)?)([a-z]++)\\s*");
    private static final BigInteger NANOS_PER_SECOND = BigInteger.valueOf(1_000_000_000);
    private static final Map<String, Long> NANOS_PER_UNIT = Map.of(
        "d", 86_400_000_000_000L, "h", 3_600_000_000_000L, "m", 60_000_000_000L,
        "s", 1_000_000_000L, "ms", 1_000_000L, "us", 1_000L, "ns", 1L
    );

    private DurationUtils() {}

    /**
     * Parses compact durations or the ISO-8601 form accepted by {@link Duration#parse}.
     * Surrounding whitespace is ignored.
     *
     * <p>In compact form, a leading sign applies to the whole duration. Units must
     * occur in descending order without repetition: {@code d} (24 hours), {@code h},
     * {@code m}, {@code s}, {@code ms}, {@code us} and {@code ns}. Components may be
     * separated by spaces. Each decimal component must represent an exact number
     * of nanoseconds.</p>
     *
     * @param text the duration text
     * @return the parsed duration
     * @throws NullPointerException if the text is null
     * @throws DateTimeParseException if the text is malformed, too precise or out of range
     */
    public static Duration parse(CharSequence text) {
        String input = Objects.requireNonNull(text, "text").toString().strip();
        boolean negative = input.startsWith("-");
        int position = negative || input.startsWith("+") ? 1 : 0;
        if (position == input.length()) {
            throw new DateTimeParseException("Expected a duration", input, position);
        }
        if (input.regionMatches(true, position, "P", 0, 1)) return Duration.parse(input);

        Matcher part = PART.matcher(input);
        BigInteger nanos = BigInteger.ZERO;
        long previousUnit = Long.MAX_VALUE;
        while (position < input.length()) {
            if (!part.region(position, input.length()).lookingAt()) {
                throw new DateTimeParseException("Expected a number followed by a unit", input, position);
            }
            Long unit = NANOS_PER_UNIT.get(part.group(2));
            if (unit == null) {
                throw new DateTimeParseException("Unknown duration unit", input, part.start(2));
            }
            if (unit >= previousUnit) {
                throw new DateTimeParseException("Units must be in descending order", input, part.start(2));
            }
            try {
                BigDecimal value = new BigDecimal(part.group(1));
                nanos = nanos.add(value.multiply(BigDecimal.valueOf(unit)).toBigIntegerExact());
            } catch (ArithmeticException e) {
                throw new DateTimeParseException("Fractional nanosecond", input, position, e);
            }
            position = part.end();
            previousUnit = unit;
        }

        // Apply the sign before narrowing so that Long.MIN_VALUE seconds remains representable.
        BigInteger[] parts = (negative ? nanos.negate() : nanos).divideAndRemainder(NANOS_PER_SECOND);
        try {
            return Duration.ofSeconds(parts[0].longValueExact(), parts[1].longValueExact());
        } catch (ArithmeticException e) {
            throw new DateTimeParseException("Duration out of range", input, 0, e);
        }
    }
}

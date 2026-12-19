package io.github.piscescup.pcommon.stream;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable decimal statistics produced by
 * {@link MoreCollectors#summarizingBigDecimal(java.util.function.Function)}.
 * The sum is exact, including for a parallel reduction. Minimum and maximum
 * retain the first occurrence among numerically equal values.
 *
 * <pre>{@code
 * var totals = Stream.of("1.2", "3.4")
 *     .collect(MoreCollectors.summarizingBigDecimal(BigDecimal::new));
 * totals.sum();                      // 4.6
 * totals.average().orElseThrow();    // 2.3
 * }</pre>
 *
 * <p>An empty reduction has count zero, sum zero, and empty extrema and
 * average. The average is computed on request so a caller can choose the
 * precision or scale without rounding any intermediate totals.
 *
 * @param count the number of values
 * @param sum   the exact sum
 * @param min   the smallest value, empty for zero values
 * @param max   the largest value, empty for zero values
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record BigDecimalSummary(long count, BigDecimal sum, Optional<BigDecimal> min, Optional<BigDecimal> max) {
    /**
     * Checks the count and the presence and order of the extrema.
     *
     * @param count the number of values
     * @param sum   the exact sum, zero for an empty reduction
     * @param min   the minimum, empty only when the count is zero
     * @param max   the maximum, empty only when the count is zero
     * @throws IllegalArgumentException for a negative count, inconsistent extrema
     *                                  or a nonzero sum with no values
     * @throws NullPointerException if any reference argument is null
     */
    public BigDecimalSummary {
        Objects.requireNonNull(sum, "sum");
        Objects.requireNonNull(min, "min");
        Objects.requireNonNull(max, "max");
        if (count < 0 || (count == 0) != min.isEmpty() || min.isEmpty() != max.isEmpty()) {
            throw new IllegalArgumentException("Inconsistent count and extrema");
        }
        if (count == 0 ? sum.signum() != 0 : min.orElseThrow().compareTo(max.orElseThrow()) > 0) {
            throw new IllegalArgumentException("Invalid empty sum or reversed extrema");
        }
    }

    /**
     * Computes the exact mean when its decimal expansion terminates.
     * Repeating decimals use {@link MathContext#DECIMAL128}.
     *
     * @return the mean, or empty if there are no values
     */
    public Optional<BigDecimal> average() {
        try {
            return average(MathContext.UNLIMITED);
        } catch (ArithmeticException repeating) {
            return average(MathContext.DECIMAL128);
        }
    }

    /**
     * Divides the exact sum by the count using the requested precision.
     *
     * @param context the precision and rounding policy
     * @return the mean, or empty if there are no values
     * @throws ArithmeticException if the result requires prohibited rounding
     */
    public Optional<BigDecimal> average(MathContext context) {
        Objects.requireNonNull(context, "context");
        return count == 0 ? Optional.empty() : Optional.of(sum.divide(BigDecimal.valueOf(count), context));
    }

    /**
     * Rounds the quotient directly to the supplied scale.
     *
     * @param scale    the desired decimal scale
     * @param rounding the rounding policy
     * @return the mean, or empty if there are no values
     * @throws ArithmeticException if the result requires prohibited rounding
     */
    public Optional<BigDecimal> average(int scale, RoundingMode rounding) {
        Objects.requireNonNull(rounding, "rounding");
        return count == 0 ? Optional.empty() : Optional.of(sum.divide(BigDecimal.valueOf(count), scale, rounding));
    }
}

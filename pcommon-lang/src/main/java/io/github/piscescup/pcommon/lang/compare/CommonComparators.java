package io.github.piscescup.pcommon.lang.compare;

import io.github.piscescup.pcommon.lang.number.NumberUtils;

import java.util.Comparator;
import java.util.concurrent.atomic.DoubleAccumulator;
import java.util.concurrent.atomic.DoubleAdder;

/**
 * Ready-to-use orders for strings and numbers. All constants sort null first.
 * Use {@link Comparator#thenComparing(Comparator)} to break ties when needed.
 *
 * <pre>{@code
 * names.sort(CommonComparators.NATURAL_STRING); // file2, file10, file100
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CommonComparators {
    private CommonComparators() {}

    /**
     * Compares strings by Unicode code point, treating each run of ASCII digits
     * as an unsigned integer of any length. Fewer leading zeros sort first.
     */
    public static final Comparator<String> NATURAL_STRING =
            Comparator.nullsFirst((left, right) -> compareText(left, right, false));

    /**
     * Uses the same digit rules as {@link #NATURAL_STRING} with locale-independent
     * case folding. Strings differing only in case compare as equal.
     */
    public static final Comparator<String> NATURAL_STRING_IGNORE_CASE =
            Comparator.nullsFirst((left, right) -> compareText(left, right, true));

    /** Compares the number of Unicode code points. Strings of equal length compare as equal. */
    public static final Comparator<String> STRING_LENGTH =
            Comparator.nullsFirst(Comparator.comparingInt(text -> text.codePointCount(0, text.length())));

    /**
     * Compares mixed numeric types by their {@linkplain NumberUtils#toBigDecimal(Number) decimal values}.
     * Negative infinity precedes finite numbers, followed by positive infinity and NaN.
     * Signed zeros compare as equal. The current value of a {@link DoubleAdder} or
     * {@link DoubleAccumulator} is read once per comparison. Keep values stable
     * while sorting. Custom number classes must supply a decimal string.
     */
    public static final Comparator<Number> NUMBER = Comparator.nullsFirst(CommonComparators::compareNumbers);

    private static int compareNumbers(Number left, Number right) {
        if (left == right) return 0;
        left = snapshot(left);
        right = snapshot(right);
        int a = numberRank(left);
        int b = numberRank(right);
        if (a != 0 || b != 0) return Integer.compare(a, b);
        return NumberUtils.toBigDecimal(left).compareTo(NumberUtils.toBigDecimal(right));
    }

    private static Number snapshot(Number value) {
        return switch (value) {
            case DoubleAdder adder -> adder.sum();
            case DoubleAccumulator accumulator -> accumulator.get();
            default -> value;
        };
    }

    private static int numberRank(Number value) {
        if (value instanceof Float || value instanceof Double) {
            double number = value.doubleValue();
            if (Double.isNaN(number)) return 2;
            if (Double.isInfinite(number)) return number < 0 ? -1 : 1;
        }
        return 0;
    }

    private static int compareText(String left, String right, boolean ignoreCase) {
        int i = 0;
        int j = 0;
        while (i < left.length() && j < right.length()) {
            int a = left.codePointAt(i);
            int b = right.codePointAt(j);
            if (isDigit(a) && isDigit(b)) {
                int endA = endOfDigits(left, i);
                int endB = endOfDigits(right, j);
                int comparison = compareDigits(left, i, endA, right, j, endB);
                if (comparison != 0) return comparison;
                i = endA;
                j = endB;
            } else {
                int comparison = ignoreCase ? Integer.compare(fold(a), fold(b)) : Integer.compare(a, b);
                if (comparison != 0) return comparison;
                i += Character.charCount(a);
                j += Character.charCount(b);
            }
        }
        return Integer.compare(left.length() - i, right.length() - j);
    }

    private static int fold(int codePoint) {
        return Character.toLowerCase(Character.toUpperCase(codePoint));
    }

    private static boolean isDigit(int codePoint) {
        return codePoint >= '0' && codePoint <= '9';
    }

    private static int endOfDigits(String text, int index) {
        while (index < text.length() && isDigit(text.charAt(index))) index++;
        return index;
    }

    private static int compareDigits(String left, int startA, int endA, String right, int startB, int endB) {
        int i = startA;
        int j = startB;
        while (i < endA && left.charAt(i) == '0') i++;
        while (j < endB && right.charAt(j) == '0') j++;

        // Comparing significant lengths first avoids parsing or overflowing long digit runs.
        int length = Integer.compare(endA - i, endB - j);
        if (length != 0) return length;
        while (i < endA) {
            int digit = Character.compare(left.charAt(i++), right.charAt(j++));
            if (digit != 0) return digit;
        }
        return Integer.compare(endA - startA, endB - startB);
    }
}

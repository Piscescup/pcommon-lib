/**
 * Reusable null-safe comparators and comparison helpers.
 *
 * <p>{@link io.github.piscescup.pcommon.lang.compare.CommonComparators}
 * provides natural string ordering (with overflow-safe digit runs), code-point
 * length ordering, and cross-type numeric comparison that orders {@code null}
 * first. {@link io.github.piscescup.pcommon.lang.compare.ObjectComparison}
 * delegates null-safe comparisons to natural order or a caller-supplied
 * {@link java.util.Comparator}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.lang.compare;

/**
 * Immutable intervals and interval algebra over naturally ordered or
 * comparator-ordered values.
 *
 * <p>{@link io.github.piscescup.pcommon.lang.range.Range} models empty,
 * bounded, half-bounded, and unbounded intervals using
 * {@link io.github.piscescup.pcommon.lang.range.BoundType} endpoints, with
 * discrete integer-domain awareness under natural ordering. Binary interval
 * operations ({@code containsRange}, {@code overlaps}, {@code intersection},
 * and {@code span}) require equal comparators except when interacting with
 * {@link io.github.piscescup.pcommon.lang.range.Range#empty()} or
 * {@link io.github.piscescup.pcommon.lang.range.Range#all()}.</p>
 *
 * <p>{@link io.github.piscescup.pcommon.lang.range.RangeSet} merges
 * connected ranges. {@link io.github.piscescup.pcommon.lang.range.RangeMap}
 * keeps adjacent mappings distinct and rejects overlaps.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.lang.range;

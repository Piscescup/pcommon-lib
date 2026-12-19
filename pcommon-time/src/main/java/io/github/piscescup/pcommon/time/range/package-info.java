/**
 * Time intervals built on {@link io.github.piscescup.pcommon.lang.range.Range}.
 * Calendar partitions use natural order. Date and time factories include the
 * start and exclude the end, closing at the maximum value when the following
 * boundary cannot be represented. Time zone conversions take an explicit zone.
 *
 * <p>Both range utilities delegate set operations to
 * {@link io.github.piscescup.pcommon.lang.range.RangeSet}. Calendar ranges
 * first convert their open and closed endpoints to whole-day boundaries.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.time.range;

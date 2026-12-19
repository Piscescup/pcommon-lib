/**
 * Operations on JDK streams. {@link io.github.piscescup.pcommon.stream.StreamUtils}
 * combines stream sources, {@link io.github.piscescup.pcommon.stream.MoreGatherers}
 * transforms elements within a pipeline, and
 * {@link io.github.piscescup.pcommon.stream.MoreCollectors} collects the results.
 *
 * <p>Merge sorted inputs with {@link io.github.piscescup.pcommon.stream.StreamUtils#mergeSorted}.
 * Decimal reductions produce an immutable {@link io.github.piscescup.pcommon.stream.BigDecimalSummary}.
 * The following example computes the two largest gaps between consecutive readings.
 * <pre>{@code
 * var gaps = Stream.of(10, 15, 23, 30)
 *         .gather(MoreGatherers.pairwise((previous, current) -> current - previous))
 *         .collect(MoreCollectors.topK(2));
 * // [8, 7]
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.stream;

/**
 * Progress, limits, digests and cancellation for byte transfers. Listeners run
 * on the copying thread. Elapsed times use a monotonic clock. Split and merge
 * operations preserve the order of bytes across file parts.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.io.transfer;

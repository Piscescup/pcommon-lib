/**
 * Cycle-safe inspection utilities for {@link java.lang.Throwable} cause chains.
 *
 * <p>{@link io.github.piscescup.pcommon.lang.exception.ExceptionUtils} tracks
 * visited throwables by object identity so self-referential cause graphs always
 * terminate safely when extracting root causes, cause chains, or matching
 * typed causes.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.lang.exception;

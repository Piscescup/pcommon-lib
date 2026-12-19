
/**
 * Provides utilities for arrays, objects and strings, and deferred computation
 * through {@link io.github.piscescup.pcommon.util.Lazy}.
 *
 * <pre>{@code
 * var value = Lazy.of(() -> " schedule ").map(String::strip);
 * String name = value.get();
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.util;

/**
 * Exception-free lookup helpers for Java {@link java.lang.Enum} types.
 *
 * <p>{@link io.github.piscescup.pcommon.lang.enums.EnumUtils} resolves enum
 * constants by exact name, case-insensitive name, or ordinal and returns
 * {@link java.util.Optional#empty()} when no constant matches. Callers must
 * pass the enum declaration type (for example, {@code constant.getDeclaringClass()}
 * for constants with class bodies).</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.lang.enums;

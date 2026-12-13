
/**
 * Provides a set of generic {@code Entry}s with fixed arity,
 * intended to model small, ordered tuples with semantic names.
 *
 * <p>Implementations of {@link io.github.piscescup.pcommon.lang.entry.Entry}
 * hold two to five components in declaration order. They can be used as
 * composite keys when their components have stable equality and hash codes.
 *
 * <p>Unlike generic collections or arrays, the entry types in this package:
 * <ul>
 *   <li>Have a fixed and explicit arity</li>
 *   <li>Provide strong generic type safety</li>
 *   <li>Emphasize semantic meaning over positional indexing</li>
 * </ul>
 *
 * <p>This package is designed to be independent of any concrete storage
 * or collection framework and can be freely used across different modules.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.lang.entry;

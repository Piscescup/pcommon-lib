/**
 * Relative-path comparisons and one-way synchronization of directory trees.
 * Synchronization preserves destination-only entries unless explicitly
 * configured to remove them. A relative-path predicate can select entries
 * on both sides. Excluded target entries survive deletion mode. Individual
 * file replacements are atomic.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.io.sync;

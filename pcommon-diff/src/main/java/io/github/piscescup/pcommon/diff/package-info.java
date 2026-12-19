/**
 * Directed comparisons of object fields, maps, collections and sets.
 * {@link io.github.piscescup.pcommon.diff.MapSnapshot} and
 * {@link io.github.piscescup.pcommon.diff.CollectionSnapshot} capture a baseline
 * for later comparison. Results are read-only and preserve encounter order.
 * Identifiers use the equality and hash code rules of {@link java.util.LinkedHashMap}
 * and must remain stable. A detailed difference can be filtered, reversed or
 * applied as a {@link io.github.piscescup.pcommon.diff.patch.MapPatch}.
 *
 * <p>{@link io.github.piscescup.pcommon.diff.ListDiff} compares ordered
 * sequences with bounded Myers search. Line-oriented edits from
 * {@link io.github.piscescup.pcommon.diff.TextDiff} can be rendered by
 * {@link io.github.piscescup.pcommon.diff.UnifiedDiffFormatter}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.diff;

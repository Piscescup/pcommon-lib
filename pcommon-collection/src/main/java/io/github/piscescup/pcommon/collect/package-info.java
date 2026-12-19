/**
 * Operations on JDK collections in encounter order.
 *
 * <ul>
 *     <li>{@link io.github.piscescup.pcommon.collect.CollectionUtils} searches and counts elements.</li>
 *     <li>{@link io.github.piscescup.pcommon.collect.ListUtils} partitions and pairs lists
 *         and exposes lazy combinations and permutations.</li>
 *     <li>{@link io.github.piscescup.pcommon.collect.SetUtils} combines sets and enumerates subsets.</li>
 *     <li>{@link io.github.piscescup.pcommon.collect.MapUtils} indexes elements and transforms mappings.</li>
 * </ul>
 *
 * <p>Transformed collections are unmodifiable shallow snapshots. Later changes
 * to a source collection do not affect the result. The elements themselves
 * are shared. Operations retain null elements, keys and values unless a
 * method specifies otherwise.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.collect;

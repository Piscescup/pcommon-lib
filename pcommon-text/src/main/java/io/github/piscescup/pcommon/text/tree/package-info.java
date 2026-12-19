/**
 * Immutable hierarchical trees composed of labels, text blocks, and embedded
 * tables.
 *
 * <p>{@link io.github.piscescup.pcommon.text.tree.TextTree} preserves insertion
 * order for both body blocks and child nodes and can embed
 * {@link io.github.piscescup.pcommon.text.table.TextTable} snapshots without
 * losing their structure. Visual formatting is configured with
 * {@link io.github.piscescup.pcommon.text.tree.TreeStyle} and delegated to
 * renderers in {@link io.github.piscescup.pcommon.text.tree.render}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.text.tree;

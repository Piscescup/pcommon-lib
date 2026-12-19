package io.github.piscescup.pcommon.text.tree;

/**
 * Branch connector and embedded table border styles for plain-text rendering
 * of a {@link TextTree}.
 *
 * <p>Each style uses the same number of display columns for a branch connector
 * and its continuation line. When rendering embedded tables,
 * {@link io.github.piscescup.pcommon.text.tree.render.PlainTextTreeRenderer}
 * pairs each style with a matching
 * {@link io.github.piscescup.pcommon.text.table.TableStyle}: {@link #SINGLE},
 * {@link #ROUNDED}, {@link #DOUBLE}, and {@link #ASCII} use the table style of
 * the same name, while {@link #INDENTED} uses
 * {@link io.github.piscescup.pcommon.text.table.TableStyle#BORDERLESS}.
 *
 * <p>{@link io.github.piscescup.pcommon.text.tree.render.PlainTextTreeRenderer}
 * defaults to {@link #SINGLE}.
 *
 * <pre>{@code
 * var tree = TextTree.builder("root")
 *         .child("src", n -> n.child("Main.java"))
 *         .child("README.md")
 *         .build();
 * String rounded = tree.toPlainText(TreeStyle.ROUNDED);
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TextTree#toPlainText(TreeStyle)
 * @see io.github.piscescup.pcommon.text.tree.render.PlainTextTreeRenderer.Builder#style(TreeStyle)
 * @since 1.0.0
 */
public enum TreeStyle {
    /**
     * Single-line branches such as {@code ├──} and {@code └──}.
     */
    SINGLE,

    /**
     * Single-line branches with a rounded final corner, {@code ╰──}.
     */
    ROUNDED,

    /**
     * Double-line branches such as {@code ╠══} and {@code ╚══}.
     */
    DOUBLE,

    /**
     * ASCII branches such as {@code |--} and {@code `--}.
     */
    ASCII,

    /**
     * Indentation using spaces only, with borderless tables.
     */
    INDENTED
}

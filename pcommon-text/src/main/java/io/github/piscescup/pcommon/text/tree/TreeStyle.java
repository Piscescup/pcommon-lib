package io.github.piscescup.pcommon.text.tree;

/**
 * Branches and table borders used when rendering a {@link TextTree} as plain text.
 * Each style uses the same number of columns for a branch and its continuation.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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

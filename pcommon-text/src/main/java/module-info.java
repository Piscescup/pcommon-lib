/**
 * Provides standalone, Unicode-aware text processing including splitting and
 * joining, named templates and positional formatting, character and wildcard
 * matching, case conversion, escaping, code-point and grapheme utilities,
 * display-width measurement, and immutable tables and trees with plain-text,
 * Markdown, and HTML renderers.
 *
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.text {
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.text.escape;
    exports io.github.piscescup.pcommon.text.format;
    exports io.github.piscescup.pcommon.text.match;
    exports io.github.piscescup.pcommon.text.naming;
    exports io.github.piscescup.pcommon.text.split;
    exports io.github.piscescup.pcommon.text.table;
    exports io.github.piscescup.pcommon.text.table.render;
    exports io.github.piscescup.pcommon.text.tree;
    exports io.github.piscescup.pcommon.text.tree.render;
    exports io.github.piscescup.pcommon.text.unicode;
}

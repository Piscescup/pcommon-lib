/**
 * Captures immutable, bounded snapshots of arbitrary Java values for inspection
 * and rendering as plain text, GitHub Flavored Markdown, or escaped HTML.
 *
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.dump {
    requires io.github.piscescup.pcommon.lang;
    requires transitive io.github.piscescup.pcommon.text;
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.dump;
}

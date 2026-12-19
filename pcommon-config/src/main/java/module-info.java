/**
 * Builds immutable configuration snapshots from ordered sources, supports typed
 * conversion and validation, and preserves full assignment override histories
 * and source origins.
 *
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.config {
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.config;
    exports io.github.piscescup.pcommon.config.source;
}

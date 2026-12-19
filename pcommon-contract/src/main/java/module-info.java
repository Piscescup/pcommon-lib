/**
 * Defines lightweight behavioral contracts for composable builders, state
 * snapshots, directed comparisons, element differences, and statistics
 * providers.
 *
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.contract {
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.contract;
    exports io.github.piscescup.pcommon.contract.diff;
    exports io.github.piscescup.pcommon.contract.exception;
}

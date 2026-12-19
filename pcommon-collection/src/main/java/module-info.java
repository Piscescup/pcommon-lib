/**
 * Provides encounter-order-preserving, null-friendly collection, list, set, and
 * map transformations returning unmodifiable shallow snapshots, along with a
 * lazy power-set view.
 *
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.collect {
    requires transitive io.github.piscescup.pcommon.lang;
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.collect;
}

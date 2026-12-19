/**
 * Provides directed comparisons of maps, keyed collections, element counts,
 * sets, and explicitly selected object fields, together with mutable-state
 * snapshots, filtering, reversal, and reversible map patches with conflict
 * detection.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.diff {
    requires transitive io.github.piscescup.pcommon.contract;
    requires io.github.piscescup.pcommon.collect;
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.diff;
    exports io.github.piscescup.pcommon.diff.change;
    exports io.github.piscescup.pcommon.diff.group;
    exports io.github.piscescup.pcommon.diff.patch;
}

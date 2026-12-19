/**
 * Provides everyday utilities covering full-primitive array operations, fluent
 * comparison builders, failable pair transforms, resettable counters, null-safe
 * string checks, {@link io.github.piscescup.pcommon.util.Lazy} computations,
 * {@link io.github.piscescup.pcommon.util.result.Try} for exceptions and
 * {@link io.github.piscescup.pcommon.util.result.Result} for business errors.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.util {
    requires transitive io.github.piscescup.pcommon.lang;
    requires transitive io.github.piscescup.pcommon.contract;
    requires transitive io.github.piscescup.pcommon.function;
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.util;
    exports io.github.piscescup.pcommon.util.counter;
    exports io.github.piscescup.pcommon.util.result;
}

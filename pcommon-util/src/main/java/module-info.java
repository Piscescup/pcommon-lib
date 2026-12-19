/**
 * Provides everyday utilities covering full-primitive array operations, fluent
 * comparison builders, failable pair transforms, resettable counters, null-safe
 * string checks, and the sealed {@link io.github.piscescup.pcommon.util.result.Try}
 * result type.
 *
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

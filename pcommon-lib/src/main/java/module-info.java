/**
 * Aggregator module that requires and re-exports every feature module of the
 * {@code pcommon} library while keeping each module as a separate JAR.
 *
 * @since 1.0.0
 */
module io.github.piscescup.pcommon {
    requires transitive io.github.piscescup.pcommon.lang;
    requires transitive io.github.piscescup.pcommon.contract;
    requires transitive io.github.piscescup.pcommon.function;
    requires transitive io.github.piscescup.pcommon.util;
    requires transitive io.github.piscescup.pcommon.text;
    requires transitive io.github.piscescup.pcommon.dump;
    requires transitive io.github.piscescup.pcommon.time;
    requires transitive io.github.piscescup.pcommon.collect;
    requires transitive io.github.piscescup.pcommon.diff;
    requires transitive io.github.piscescup.pcommon.stream;
    requires transitive io.github.piscescup.pcommon.io;
    requires transitive io.github.piscescup.pcommon.config;
    requires static org.jetbrains.annotations;
}

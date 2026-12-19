/**
 * Provides Java 25 stream combinators, sequential
 * {@link java.util.stream.Gatherer} implementations, and parallel-safe
 * {@link java.util.stream.Collector} implementations.
 *
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.stream {
    requires transitive io.github.piscescup.pcommon.lang;
    requires transitive io.github.piscescup.pcommon.function;
    requires io.github.piscescup.pcommon.collect;
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.stream;
}

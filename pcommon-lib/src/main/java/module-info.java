/**
 * The {@code io.github.piscescup:pcommon-lib} dependency brings in all
 * pcommon feature modules as separate JARs. On the module path, requiring
 * {@code io.github.piscescup.pcommon} gives access to their exported APIs.
 *
 * <p>Applications can also depend on individual modules. Maven then resolves
 * only their required dependencies.</p>
 * <ul>
 *     <li>{@code pcommon-lang} provides core types, reflection and validation.</li>
 *     <li>{@code pcommon-contract} provides builder, snapshot, comparison and statistics interfaces.</li>
 *     <li>{@code pcommon-function} provides functional interfaces and depends on {@code pcommon-lang}.</li>
 *     <li>{@code pcommon-util} uses {@code pcommon-lang}, {@code pcommon-contract}
 *         and {@code pcommon-function}.</li>
 *     <li>{@code pcommon-text} provides standalone text processing.</li>
 *     <li>{@code pcommon-dump} captures and displays object snapshots using
 *         {@code pcommon-lang} and {@code pcommon-text}.</li>
 *     <li>{@code pcommon-time} provides calendars, time ranges, formatting and elapsed time
 *         measurement using {@code pcommon-lang}.</li>
 *     <li>{@code pcommon-collection} provides collection operations and depends on {@code pcommon-lang}.</li>
 *     <li>{@code pcommon-diff} compares maps, collections and sets using
 *         {@code pcommon-contract} and {@code pcommon-collection}.</li>
 *     <li>{@code pcommon-stream} provides stream operations, gatherers and collectors using
 *         {@code pcommon-lang}, {@code pcommon-function} and {@code pcommon-collection}.</li>
 *     <li>{@code pcommon-io} provides stream adapters, text readers, file statistics, checked transfers,
 *         snapshots, watching and synchronization using {@code pcommon-lang}, {@code pcommon-contract}
 *         and {@code pcommon-function}.</li>
 *     <li>{@code pcommon-config} loads configuration snapshots with typed validation and origin tracking.</li>
 * </ul>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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

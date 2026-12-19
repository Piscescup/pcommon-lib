/**
 * Provides bounded file and resource I/O, atomic writes, exact byte-size
 * arithmetic and formatting, bounded ZIP archives, lexical filename and path helpers, reusable file
 * queries and statistics, verified transfers, file splitting and merging,
 * directory snapshots/comparison/watching/synchronization, stream decorators
 * and charset adapters, and BOM/line/reverse/tail text readers.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.io {
    requires transitive io.github.piscescup.pcommon.lang;
    requires transitive io.github.piscescup.pcommon.contract;
    requires transitive io.github.piscescup.pcommon.function;
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.io;
    exports io.github.piscescup.pcommon.io.archive;
    exports io.github.piscescup.pcommon.io.exception;
    exports io.github.piscescup.pcommon.io.file;
    exports io.github.piscescup.pcommon.io.reader;
    exports io.github.piscescup.pcommon.io.size;
    exports io.github.piscescup.pcommon.io.stream;
    exports io.github.piscescup.pcommon.io.sync;
    exports io.github.piscescup.pcommon.io.transfer;
    exports io.github.piscescup.pcommon.io.watch;
}

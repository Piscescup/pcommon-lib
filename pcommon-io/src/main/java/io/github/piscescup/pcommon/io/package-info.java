/**
 * Utilities for files, paths, class path resources and caller-owned streams.
 * {@link io.github.piscescup.pcommon.io.FileUtils} and
 * {@link io.github.piscescup.pcommon.io.ResourceUtils} close resources they
 * open for complete reads. {@link io.github.piscescup.pcommon.io.IOUtils}
 * leaves streams open during reads and copies. Its adapters close the wrapped
 * sources and destinations. Unless documented otherwise, arguments must be non-null.
 *
 * <p>Bounded reads reject excess data with
 * {@link io.github.piscescup.pcommon.io.exception.SizeLimitExceededException}.
 * Byte counts use {@link io.github.piscescup.pcommon.io.size.DataSize}.
 * Text methods report malformed input instead of replacing it silently.
 *
 * <p>Use {@link io.github.piscescup.pcommon.io.stream.ReplayableInput} for
 * repeated reads, {@link io.github.piscescup.pcommon.io.reader.LineReader}
 * for numbered text and {@link io.github.piscescup.pcommon.io.transfer.CopyOptions}
 * for progress, cancellation and digest verification. A
 * {@link io.github.piscescup.pcommon.io.file.FileQuery} can be summarized, captured as
 * a snapshot or watched for changes. Use
 * {@link io.github.piscescup.pcommon.io.sync.DirectoryComparison} to compare separate roots.
 *
 * <pre>{@code
 * var limit = DataSize.parse("4 KiB");
 * Path path = directory.resolve("settings.txt");
 * FileUtils.writeAtomically(path, "port=8080");
 * String settings = FileUtils.readUtf8(path, limit);
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.io;

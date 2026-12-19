/**
 * Deterministic ZIP creation and bounded extraction. Archive entry names
 * use forward slashes and the same portable relative-path rules in both
 * directions. Progress reports count uncompressed bytes.
 *
 * <pre>{@code
 * var input = FileQuery.from(source).recursive().filesOnly();
 * ZipArchiver.builder().build().archive(input, zip);
 * var preview = ZipExtractor.builder().dryRun(true).build().extract(zip, target);
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.io.archive;

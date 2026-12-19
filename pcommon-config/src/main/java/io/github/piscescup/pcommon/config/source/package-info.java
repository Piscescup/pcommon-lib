/**
 * Sources of raw configuration entries. {@link io.github.piscescup.pcommon.config.source.MapConfigSource}
 * captures a fixed snapshot. The following sources read fresh snapshots on each load.
 * <ul>
 *     <li>{@link io.github.piscescup.pcommon.config.source.EnvironmentConfigSource}
 *         maps environment variables explicitly or by prefix.</li>
 *     <li>{@link io.github.piscescup.pcommon.config.source.SystemPropertiesConfigSource}
 *         reads all, selected or prefix-matched JVM properties.</li>
 *     <li>{@link io.github.piscescup.pcommon.config.source.PropertiesConfigSource}
 *         reads required or optional UTF-8 files and class path resources.</li>
 * </ul>
 * Implement {@link io.github.piscescup.pcommon.config.source.ConfigSource} to read another source.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.config.source;

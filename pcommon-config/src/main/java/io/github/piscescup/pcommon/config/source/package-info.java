/**
 * Sources of raw configuration entries. {@link io.github.piscescup.pcommon.config.source.MapConfigSource}
 * captures a fixed snapshot. The following sources read fresh snapshots on each load.
 * <ul>
 *     <li>{@link io.github.piscescup.pcommon.config.source.EnvironmentConfigSource}
 *         maps selected environment variables to configuration keys.</li>
 *     <li>{@link io.github.piscescup.pcommon.config.source.SystemPropertiesConfigSource}
 *         reads all or selected JVM system properties.</li>
 *     <li>{@link io.github.piscescup.pcommon.config.source.PropertiesConfigSource}
 *         reads UTF-8 properties from a file or class path resource.</li>
 * </ul>
 * Implement {@link io.github.piscescup.pcommon.config.source.ConfigSource} to read another source.
 *
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.config.source;

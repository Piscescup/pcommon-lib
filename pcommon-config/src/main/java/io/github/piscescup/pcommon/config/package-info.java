/**
 * {@link io.github.piscescup.pcommon.config.Config} loads sources in registration
 * order and retains a {@link io.github.piscescup.pcommon.config.ConfigProperty}
 * for each supplied key. A {@link io.github.piscescup.pcommon.config.ConfigDefinition}
 * converts and validates the winning entry, or supplies a typed default for
 * a missing key. {@link io.github.piscescup.pcommon.config.ConfigResolution}
 * distinguishes a successful read, a missing value and a failed interpretation.
 *
 * <p>Use {@link io.github.piscescup.pcommon.config.Config#scope(String)}
 * to strip a prefix while retaining source history. Bulk validation reports
 * all failed definitions in one {@link io.github.piscescup.pcommon.config.ConfigValidationException}.
 *
 * <pre>{@code
 * var config = Config.builder().optionalClasspath("service.properties").build();
 * var server = config.scope("server.");
 * server.validateAll(List.of(ConfigDefinition.integer("port"), ConfigDefinition.duration("timeout")));
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.config;

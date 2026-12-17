/**
 * {@link io.github.piscescup.pcommon.config.Config} loads sources in registration
 * order and retains a {@link io.github.piscescup.pcommon.config.ConfigProperty}
 * for each supplied key. A {@link io.github.piscescup.pcommon.config.ConfigDefinition}
 * converts and validates the winning entry, or supplies a typed default for
 * a missing key. {@link io.github.piscescup.pcommon.config.ConfigResolution}
 * distinguishes a successful read, a missing value and a failed interpretation.
 *
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.config;

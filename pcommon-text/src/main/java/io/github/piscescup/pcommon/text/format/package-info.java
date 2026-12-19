/**
 * Pre-parsed named text templates and positional string formatting.
 *
 * <ul>
 *     <li>{@link io.github.piscescup.pcommon.text.format.TextTemplate} compiles
 *         {@code ${name}} and {@code ${name:default}} placeholders (or custom
 *         delimiters) once for repeated rendering. It lists required names and
 *         can report every missing variable before rendering.</li>
 *     <li>{@link io.github.piscescup.pcommon.text.format.StringFormatter}
 *         formats sequential {@code {}} and indexed {@code {0}} placeholders in
 *         a single pass with backslash escaping.</li>
 * </ul>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.text.format;

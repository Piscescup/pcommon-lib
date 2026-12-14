/**
 * The {@code io.github.piscescup:pcommon-lib} dependency brings in all
 * pcommon modules. Each module remains a separate JAR on the class path.
 *
 * <p>Applications can also depend on individual modules. Maven then resolves
 * only their required dependencies.</p>
 * <ul>
 *     <li>{@code pcommon-lang} provides core types, reflection and validation.</li>
 *     <li>{@code pcommon-contract} provides shared interfaces.</li>
 *     <li>{@code pcommon-function} provides functional interfaces and depends on {@code pcommon-lang}.</li>
 *     <li>{@code pcommon-util} uses {@code pcommon-lang}, {@code pcommon-contract}
 *         and {@code pcommon-function}.</li>
 *     <li>{@code pcommon-text} provides standalone text processing.</li>
 *     <li>{@code pcommon-time} provides calendars, time ranges, formatting and elapsed time
 *         measurement using {@code pcommon-lang}.</li>
 *     <li>{@code pcommon-collection} provides collection operations and depends on {@code pcommon-lang}.</li>
 *     <li>{@code pcommon-stream} provides stream operations, gatherers and collectors using
 *         {@code pcommon-lang}, {@code pcommon-function} and {@code pcommon-collection}.</li>
 * </ul>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon;

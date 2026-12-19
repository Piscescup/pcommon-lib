/**
 * Unicode code-point, extended grapheme cluster, normalization, and terminal
 * display-width utilities.
 *
 * <ul>
 *     <li>{@link io.github.piscescup.pcommon.text.unicode.UnicodeUtils} handles
 *         code-point and grapheme counting, slicing, reversal, and NFC/NFD/NFKC/NFKD
 *         normalization and removes combining marks after decomposition.</li>
 *     <li>{@link io.github.piscescup.pcommon.text.unicode.TextWidth} estimates
 *         monospaced terminal column widths (including East Asian wide characters
 *         and emoji sequences) and supports padding, truncation, and wrapping.</li>
 * </ul>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.text.unicode;

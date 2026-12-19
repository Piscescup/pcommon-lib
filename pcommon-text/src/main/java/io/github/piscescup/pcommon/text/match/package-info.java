/**
 * Code-point character matchers and ReDoS-safe wildcard matching.
 *
 * <ul>
 *     <li>{@link io.github.piscescup.pcommon.text.match.CharMatcher} implements
 *         {@link java.util.function.IntPredicate} for composable matching,
 *         trimming, retaining, and collapsing over Unicode code points.</li>
 *     <li>{@link io.github.piscescup.pcommon.text.match.WildcardMatcher}
 *         compiles glob-style {@code *} and {@code ?} patterns using an
 *         iterative polynomial-time algorithm without regular expressions.</li>
 *     <li>{@link io.github.piscescup.pcommon.text.match.StringSimilarity}
 *         computes edit distances and Jaro-Winkler scores by code point.</li>
 * </ul>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.text.match;

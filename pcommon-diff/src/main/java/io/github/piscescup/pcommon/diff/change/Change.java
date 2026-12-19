package io.github.piscescup.pcommon.diff.change;

/**
 * Sealed representation of a single change to an identified item between an
 * original state and a new state.
 *
 * <p>The permitted subtypes are {@link Creation}, {@link Modification}, and
 * {@link Deletion}, allowing exhaustive pattern-matching {@code switch}
 * expressions without a {@code default} branch. Both {@link #identifier()} and
 * associated item values may be {@code null}; the concrete subtype distinguishes
 * which states contain the identifier.
 *
 * <p>All built-in implementations are shallowly immutable Java records that
 * retain references as supplied and invert cleanly via {@link #reverse()}
 * ({@link Creation} and {@link Deletion} exchange roles, and
 * {@link Modification} swaps its before and after values).
 *
 * <pre>{@code
 * String describe = switch (change) {
 *     case Creation<String, Integer> c -> "+" + c.identifier() + "=" + c.item();
 *     case Modification<String, Integer> m -> "~" + m.identifier() + ":" + m.before() + "->" + m.after();
 *     case Deletion<String, Integer> d -> "-" + d.identifier() + "=" + d.item();
 * };
 * }</pre>
 *
 * @param <I> the identifier type
 * @param <T> the item type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see io.github.piscescup.pcommon.diff.DetailedDifference
 * @see io.github.piscescup.pcommon.diff.group.ChangeGroup
 * @see io.github.piscescup.pcommon.diff.patch.MapPatch
 * @since 1.0.0
 */
public sealed interface Change<I, T> permits Creation, Modification, Deletion {
    /**
     * {@return the identifier of the changed item}
     */
    I identifier();

    /**
     * {@return the inverse change, with the same identifier}
     */
    Change<I, T> reverse();
}

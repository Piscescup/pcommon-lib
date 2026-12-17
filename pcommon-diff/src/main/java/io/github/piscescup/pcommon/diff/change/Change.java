package io.github.piscescup.pcommon.diff.change;

/**
 * A change to one identified item between two states. Both the identifier
 * and the item may be {@code null}. The kind of change indicates which
 * states contain the identifier.
 *
 * @param <I> the identifier type
 * @param <T> the item type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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

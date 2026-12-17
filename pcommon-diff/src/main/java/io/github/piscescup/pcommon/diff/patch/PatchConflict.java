package io.github.piscescup.pcommon.diff.patch;

import io.github.piscescup.pcommon.diff.change.Change;
import io.github.piscescup.pcommon.diff.change.Creation;
import io.github.piscescup.pcommon.diff.change.Deletion;
import io.github.piscescup.pcommon.diff.change.Modification;

import java.util.Objects;

/**
 * A change whose starting state differs from the target. Presence is
 * tracked separately because a present key may map to {@code null}.
 *
 * @param <I>           the key type
 * @param <T>           the value type
 * @param change        the change that could not be applied as recorded
 * @param actualPresent whether the target contains the key
 * @param actualValue   the target value, or {@code null} when absent
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record PatchConflict<I, T>(Change<I, T> change, boolean actualPresent, T actualValue) {
    /**
     * Checks that the target state conflicts with the change.
     *
     * @throws NullPointerException     if the change is null
     * @throws IllegalArgumentException if an absent entry has a value or the target
     *                                  matches the recorded starting state
     */
    public PatchConflict {
        Objects.requireNonNull(change, "change");
        if (!actualPresent && actualValue != null) {
            throw new IllegalArgumentException("An absent key cannot have a value");
        }
        if (matches(change, actualPresent, actualValue)) {
            throw new IllegalArgumentException("The target matches the recorded starting state");
        }
    }

    /**
     * {@return the affected key, possibly null}
     */
    public I identifier() {
        return change.identifier();
    }

    /**
     * {@return whether this change requires an existing entry}
     */
    public boolean expectedPresent() {
        return !(change instanceof Creation<?, ?>);
    }

    /**
     * {@return the recorded original value, or null for a creation}
     */
    public T expectedValue() {
        return expectedValue(change);
    }

    static <I, T> boolean matches(Change<I, T> change, boolean actualPresent, T actualValue) {
        return change instanceof Creation<?, ?> ? !actualPresent
            : actualPresent && Objects.equals(expectedValue(change), actualValue);
    }

    private static <I, T> T expectedValue(Change<I, T> change) {
        return switch (change) {
            case Creation<I, T> _ -> null;
            case Modification<I, T> edit -> edit.before();
            case Deletion<I, T> removal -> removal.item();
        };
    }
}

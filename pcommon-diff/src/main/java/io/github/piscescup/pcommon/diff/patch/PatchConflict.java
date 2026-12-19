package io.github.piscescup.pcommon.diff.patch;

import io.github.piscescup.pcommon.diff.change.Change;
import io.github.piscescup.pcommon.diff.change.Creation;
import io.github.piscescup.pcommon.diff.change.Deletion;
import io.github.piscescup.pcommon.diff.change.Modification;

import java.util.Objects;

/**
 * Immutable record describing a {@link Change} whose expected starting state
 * differs from the target map.
 *
 * <p>Key presence ({@code actualPresent}) is tracked separately from
 * {@code actualValue} because a present key may legitimately map to
 * {@code null}. A {@link Creation} expects an absent key, whereas a
 * {@link Modification} or {@link Deletion} expects a present key whose value
 * matches the recorded original value via {@link Objects#equals(Object, Object)}.
 *
 * <p>The compact constructor enforces that {@code change} is non-null, that an
 * absent key does not carry a non-null {@code actualValue}, and that the
 * supplied target state actually conflicts with {@code change}. Equality,
 * hashing, and {@code toString()} follow standard record semantics; references
 * to {@code change} and {@code actualValue} are retained without copying.
 *
 * <pre>{@code
 * for (PatchConflict<String, Integer> conflict : patch.conflicts(target)) {
 *     String state = conflict.actualPresent()
 *             ? String.valueOf(conflict.actualValue())
 *             : "<absent>";
 *     System.out.println(conflict.identifier() + ": expected "
 *             + conflict.expectedValue() + ", found " + state);
 * }
 * }</pre>
 *
 * @param <I>           the key type
 * @param <T>           the value type
 * @param change        the change that could not be applied as recorded
 * @param actualPresent whether the target contains the key
 * @param actualValue   the target value, or {@code null} when absent
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see MapPatch#conflicts(java.util.Map)
 * @see PatchConflictException
 * @see ConflictPolicy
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

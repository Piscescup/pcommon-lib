package io.github.piscescup.pcommon.diff;

import static java.util.Objects.requireNonNull;

/**
 * Immutable record capturing the original and new values of a single named
 * field reported by an {@link ObjectDiffer}.
 *
 * <p>The field {@code name} must be non-null and non-blank and is preserved
 * exactly as registered (case-sensitive). Both {@code before} and
 * {@code after} may be {@code null} and are retained by reference without
 * defensive copying. Whether a field is considered changed is determined by the
 * field's comparison policy on the {@link ObjectDiffer}.
 *
 * <p>Equality, hashing, and {@code toString()} follow standard record
 * semantics over all three components. Keep referenced field values stable
 * while storing instances in hash-based collections. Instances are thread-safe
 * when their referenced values are not concurrently mutated.
 *
 * <pre>{@code
 * FieldChange<String> change = new FieldChange<>("email", "old@example.com", "new@example.com");
 * FieldChange<String> undone = change.reverse(); // before="new@example.com", after="old@example.com"
 * }</pre>
 *
 * @param <T>    the field value type
 * @param name   the field name as registered with the differ
 * @param before the original value
 * @param after  the new value
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see ObjectDiff
 * @see ObjectDiffer
 * @since 1.0.0
 */
public record FieldChange<T>(String name, T before, T after) {
    /**
     * Retains the supplied values by reference.
     *
     * @throws NullPointerException     if the name is null
     * @throws IllegalArgumentException if the name is blank
     */
    public FieldChange {
        requireName(name);
    }

    static void requireName(String name) {
        if (requireNonNull(name, "name").isBlank()) throw new IllegalArgumentException("Blank field name");
    }

    /**
     * {@return a change with the same field name and the two values swapped}
     */
    public FieldChange<T> reverse() {
        return new FieldChange<>(name, after, before);
    }
}

package io.github.piscescup.pcommon.diff;

import static java.util.Objects.requireNonNull;

/**
 * The original and new values of one named field. Both values may be
 * {@code null}. The comparison policy determines whether the field changed.
 *
 * @param <T>    the field value type
 * @param name   the field name as registered with the differ
 * @param before the original value
 * @param after  the new value
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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

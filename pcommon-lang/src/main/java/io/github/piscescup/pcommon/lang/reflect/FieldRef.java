package io.github.piscescup.pcommon.lang.reflect;

import static io.github.piscescup.pcommon.lang.validation.ArgumentValidation.requiresNotBlank;

/**
 * An immutable reference to a field by its exact name.
 * A field is selected from the type passed to {@code resolve}. A field
 * hidden by a subclass does not change an existing reader.
 *
 * @param name the field name
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see AccessorRef#field(String)
 * @since 1.0.0
 */
public record FieldRef(String name) implements AccessorRef {
    /**
     * Validates the name without looking up a field.
     *
     * @param name the exact field name
     * @throws IllegalArgumentException if {@code name} is null or blank
     */
    public FieldRef {
        requiresNotBlank(name, "Field name must not be blank");
    }
}

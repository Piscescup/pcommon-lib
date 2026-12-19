package io.github.piscescup.pcommon.lang.reflect;

import static io.github.piscescup.pcommon.lang.validation.ArgumentValidation.requiresNotBlank;

/**
 * An immutable, thread-safe {@link AccessorRef} that identifies a field by its
 * exact name.
 *
 * <p>Construction validates only that {@code name} is non-null and not blank
 * (throwing {@link IllegalArgumentException} otherwise); the name is stored
 * verbatim without trimming, and no class lookup or access check is performed
 * until resolution. This record retains no target class, object reference, or
 * access permission.
 *
 * <p>During resolution through {@link AccessorRef}, the field is selected from
 * the supplied target type using the chosen {@link AccessPolicy} (with
 * {@link AccessPolicy#DECLARED} searching via
 * {@link FieldUtils#findField(Class, String)} before falling back to public
 * lookup). A field hidden by a subclass does not alter a reader already resolved
 * against a superclass. Value-based {@code equals}, {@code hashCode}, and
 * {@code toString} are derived from {@code name}.
 *
 * <pre>{@code
 * FieldRef ref = new FieldRef("value");
 * Accessor<MyHolder, String> reader = ref.resolve(MyHolder.class, String.class);
 * var max = new FieldRef("MAX_VALUE").resolveStatic(Integer.class, Integer.class);
 * }</pre>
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

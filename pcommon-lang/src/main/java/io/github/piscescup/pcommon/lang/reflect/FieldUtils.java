package io.github.piscescup.pcommon.lang.reflect;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Utility methods for looking up declared {@link Field} objects along a class
 * and its superclass hierarchy.
 *
 * <p>Traversal starts at the supplied {@code Class} and follows
 * {@link Class#getSuperclass()} up to {@link Object}; implemented interfaces
 * are not searched. Lookups inspect all declared fields regardless of visibility
 * (including {@code private} declarations) without calling
 * {@code setAccessible} or altering Java access checks.
 *
 * <p>{@link #findField(Class, String)} returns the closest matching declaration
 * (including static or synthetic fields if named).
 * {@link #getInstanceFields(Class)} returns an unmodifiable {@link List} of all
 * non-static, non-synthetic fields, preserving shadowed superclass declarations
 * in subclass-before-superclass order; order within each declaring class is
 * unspecified per {@link Class#getDeclaredFields()}.
 *
 * <pre>{@code
 * Optional<Field> field = FieldUtils.findField(MySubclass.class, "id");
 * List<Field> instanceFields = FieldUtils.getInstanceFields(MySubclass.class);
 * }</pre>
 *
 * <p>All methods require non-null arguments and throw {@link NullPointerException}
 * otherwise. This class cannot be instantiated, holds no mutable state, and is
 * thread-safe.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FieldUtils {
    private FieldUtils() {
    }

    /**
     * Searches from the supplied class towards its superclasses. A field declared
     * in a subclass takes precedence over a field of the same name in a superclass.
     *
     * @param type the starting class
     * @param name the exact declared field name
     * @return the closest declaration, or an empty result
     */
    public static Optional<Field> findField(Class<?> type, String name) {
        requireNonNull(type, "type");
        requireNonNull(name, "name");
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return Optional.of(current.getDeclaredField(name));
            } catch (NoSuchFieldException ignored) {
                // Continue with the superclass.
            }
        }
        return Optional.empty();
    }

    /**
     * Lists non-static, non-synthetic fields, starting with the most derived class.
     * Hidden fields are retained because each declaration has its own storage.
     * The order within each declaring class is unspecified.
     *
     * @param type the starting class
     * @return an immutable list of instance fields
     */
    public static List<Field> getInstanceFields(Class<?> type) {
        requireNonNull(type, "type");
        var fields = new ArrayList<Field>();
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (!field.isSynthetic() && !Modifier.isStatic(field.getModifiers())) fields.add(field);
            }
        }
        return List.copyOf(fields);
    }
}

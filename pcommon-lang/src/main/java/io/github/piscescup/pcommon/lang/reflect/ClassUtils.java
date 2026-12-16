package io.github.piscescup.pcommon.lang.reflect;

/**
 * Null-safe access to runtime classes and reference array component types.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ClassUtils {
    private ClassUtils() {}

    /**
     * Returns the runtime class, which may be a subtype of the declared type.
     *
     * @param <T> the type of the object
     * @param object the object to get the class from
     * @return the runtime class, or {@code null} for a null reference
     */
    @SuppressWarnings("unchecked")
    public static <T> Class<? extends T> getClass(final T object) {
        return object == null ? null : (Class<? extends T>) object.getClass();
    }

    /**
     * Returns the runtime component type of a reference array class.
     * For example, an {@code Integer[]} stored in a {@code Number[]} variable
     * still has {@code Integer.class} as its component type.
     *
     * @param <T> the declared component type
     * @param clazz the array class
     * @return the component class, or {@code null} for a null class
     */
    @SuppressWarnings("unchecked")
    public static <T> Class<? extends T> getComponentType(Class<? extends T[]> clazz) {
        return clazz == null ? null : (Class<? extends T>) clazz.getComponentType();
    }
}

package io.github.piscescup.pcommon.lang.reflect;

import java.lang.invoke.MethodType;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Utility methods for runtime {@link Class} tokens, primitive wrapper
 * normalization, and reference array component types.
 *
 * <p>Null handling differs by method: {@link #boxed(Class)} requires a non-null
 * class token and throws {@link NullPointerException} for {@code null}, whereas
 * {@link #getClass(Object)} and {@link #getComponentType(Class)} are null-safe
 * and return {@code null} when given {@code null}.
 *
 * <pre>{@code
 * Class<Integer> wrapper = ClassUtils.boxed(int.class);                 // Integer.class
 * Class<Void> voidWrapper = ClassUtils.boxed(void.class);               // Void.class
 * Class<? extends CharSequence> type = ClassUtils.getClass((CharSequence) "hi"); // String.class
 * Class<? extends Integer> elem = ClassUtils.getComponentType(Integer[].class);  // Integer.class
 * }</pre>
 *
 * <p>This class cannot be instantiated, holds no mutable state, and is thread-safe.
 *
 * @implNote {@link #boxed(Class)} delegates primitive wrapping to
 * {@link MethodType#wrap()} so that all primitive types and {@code void.class}
 * map consistently to their wrapper classes.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ClassUtils {
    private ClassUtils() {
    }

    /**
     * Converts a primitive class token to its wrapper class. Reference and
     * array classes pass through unchanged. For example, {@code boxed(int.class)}
     * returns {@code Integer.class} and {@code boxed(void.class)} returns
     * {@code Void.class}.
     *
     * @param type the class token to normalize
     * @param <T>  the corresponding reference type
     * @return the class used for boxed values
     * @throws NullPointerException if {@code type} is null
     */
    @SuppressWarnings("unchecked")
    public static <T> Class<T> boxed(Class<T> type) {
        requireNonNull(type, "type");
        if (!type.isPrimitive()) return type;
        // A primitive class literal already carries its wrapper as the type argument of Class.
        return (Class<T>) MethodType.methodType(type).wrap().returnType();
    }

    /**
     * Returns the runtime class, which may be a subtype of the declared type.
     *
     * @param <T>    the type of the object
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
     * @param <T>   the declared component type
     * @param clazz the array class
     * @return the component class, or {@code null} for a null class
     */
    @SuppressWarnings("unchecked")
    public static <T> Class<? extends T> getComponentType(Class<? extends T[]> clazz) {
        return clazz == null ? null : (Class<? extends T>) clazz.getComponentType();
    }
}

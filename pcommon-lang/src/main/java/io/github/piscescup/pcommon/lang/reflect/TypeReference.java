package io.github.piscescup.pcommon.lang.reflect;

import io.github.piscescup.pcommon.lang.type.TypeUtils;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/**
 * Captures a type argument from a subclass declaration, including nested generic
 * arguments, wildcards and arrays.
 *
 * <pre>{@code
 * var reference = new TypeReference<Map<String, List<Integer>>>() {};
 * Type type = reference.getType();
 * Class<?> raw = reference.getRawType(); // Map.class
 * }</pre>
 *
 * <p>The class extending {@code TypeReference} must specify the complete type.
 * For example, {@code new TypeReference<List<T>>() {}} inside a generic method
 * still contains the variable {@code T} at runtime and is rejected.</p>
 *
 * @param <T> the type described by this reference
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public abstract class TypeReference<T> {
    private final Type type;
    private final Class<?> rawType;

    /**
     * Reads the type from the declaration of the subclass.
     *
     * @throws IllegalStateException if the type argument is missing or contains a type variable
     */
    protected TypeReference() {
        Class<?> declaration = getClass();
        while (declaration.getSuperclass() != TypeReference.class) {
            declaration = declaration.getSuperclass();
        }
        if (!(declaration.getGenericSuperclass() instanceof ParameterizedType parent)) {
            throw new IllegalStateException("TypeReference requires a type argument");
        }
        type = parent.getActualTypeArguments()[0];
        if (!TypeUtils.isResolved(type)) {
            throw new IllegalStateException("Unresolved type variable in " + type.getTypeName()
                    + ". Specify a concrete type in the subclass declaration.");
        }
        rawType = TypeUtils.getRawType(type);
    }

    /**
     * {@return the complete captured type, including its generic arguments}
     */
    public final Type getType() {
        return type;
    }

    /**
     * {@return the erased class, for example {@code List[].class} for {@code List<String>[]}}
     */
    public final Class<?> getRawType() {
        return rawType;
    }

    @Override
    public final boolean equals(Object other) {
        return other instanceof TypeReference<?> reference && type.equals(reference.type);
    }

    @Override
    public final int hashCode() {
        return type.hashCode();
    }

    @Override
    public final String toString() {
        return type.getTypeName();
    }
}

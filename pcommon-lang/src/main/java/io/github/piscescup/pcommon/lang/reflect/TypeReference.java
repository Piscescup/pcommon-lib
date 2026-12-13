package io.github.piscescup.pcommon.lang.reflect;

import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;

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
        requireResolved(type);
        rawType = rawClass(type);
    }

    private static void requireResolved(Type type) {
        if (type instanceof TypeVariable<?> variable) {
            throw new IllegalStateException("Unresolved type variable " + variable.getName()
                    + " in TypeReference. Specify a concrete type in the subclass declaration.");
        }
        if (type instanceof ParameterizedType parameterized) {
            Type owner = parameterized.getOwnerType();
            if (owner != null) requireResolved(owner);
            for (Type argument : parameterized.getActualTypeArguments()) requireResolved(argument);
        } else if (type instanceof GenericArrayType array) {
            requireResolved(array.getGenericComponentType());
        } else if (type instanceof WildcardType wildcard) {
            for (Type bound : wildcard.getUpperBounds()) requireResolved(bound);
            for (Type bound : wildcard.getLowerBounds()) requireResolved(bound);
        }
    }

    private static Class<?> rawClass(Type type) {
        return switch (type) {
            case Class<?> clazz -> clazz;
            case ParameterizedType parameterized -> (Class<?>) parameterized.getRawType();
            case GenericArrayType array -> rawClass(array.getGenericComponentType()).arrayType();
            default -> throw new IllegalStateException("Cannot determine the raw class of " + type);
        };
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

package io.github.piscescup.pcommon.lang.type;

import java.lang.reflect.*;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Utility methods for inspecting generic {@link Type} hierarchies returned by
 * Java reflection.
 *
 * <p>Both methods handle the five standard reflective type forms:
 * {@link Class}, {@link ParameterizedType}, {@link GenericArrayType},
 * {@link TypeVariable}, and {@link WildcardType}. Supplying {@code null} throws
 * {@link NullPointerException}; supplying any other custom {@link Type}
 * implementation throws {@link IllegalArgumentException}.
 *
 * <p>{@link #isResolved(Type)} recursively verifies that no {@link TypeVariable}
 * appears anywhere in the type (including enclosing owner types, parameterized
 * type arguments, array component types, and both upper and lower wildcard
 * bounds), treating any {@link Class} literal as resolved even when raw.
 * {@link #getRawType(Type)} computes the erased {@link Class} while preserving
 * array dimensions, using the first upper bound for type variables and
 * wildcards (for example, {@code ? super Integer} erases to {@code Object.class}).
 *
 * <pre>{@code
 * Type fieldType = MyClass.class.getDeclaredField("names").getGenericType();
 * boolean resolved = TypeUtils.isResolved(fieldType); // true for List<String>
 * Class<?> raw = TypeUtils.getRawType(fieldType);     // List.class
 * }</pre>
 *
 * <p>This class cannot be instantiated, holds no mutable state, and is thread-safe.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TypeUtils {
    private TypeUtils() {
    }

    /**
     * Checks the full signature for unbound type variables, including enclosing
     * types, array components and wildcard bounds. A class literal has no explicit
     * type arguments, so even a raw class such as {@code List.class} is resolved.
     *
     * @param type the type to inspect
     * @return true if no part of the type mentions a type variable
     */
    public static boolean isResolved(Type type) {
        requireNonNull(type, "type");
        return switch (type) {
            case Class<?> ignored -> true;
            case TypeVariable<?> ignored -> false;
            case GenericArrayType array -> isResolved(array.getGenericComponentType());
            case WildcardType wildcard -> allResolved(wildcard.getUpperBounds())
                && allResolved(wildcard.getLowerBounds());
            case ParameterizedType parameterized -> {
                Type owner = parameterized.getOwnerType();
                yield (owner == null || isResolved(owner)) && allResolved(parameterized.getActualTypeArguments());
            }
            default -> throw new IllegalArgumentException("Unsupported type " + type);
        };
    }

    private static boolean allResolved(Type[] types) {
        for (Type type : types) {
            if (!isResolved(type)) return false;
        }
        return true;
    }

    /**
     * Gets the erased class of a type, preserving array dimensions.
     * For a variable or wildcard the first upper bound determines the result.
     * For example, {@code ? super Integer} has upper bound {@code Object}.
     *
     * @param type a reflective type
     * @return the erased class, such as {@code List[].class} for {@code List<String>[]}
     * @throws IllegalArgumentException if the type is not a standard Java reflection type
     */
    public static Class<?> getRawType(Type type) {
        requireNonNull(type, "type");
        return switch (type) {
            case Class<?> clazz -> clazz;
            case ParameterizedType parameterized -> getRawType(parameterized.getRawType());
            case GenericArrayType array -> getRawType(array.getGenericComponentType()).arrayType();
            case TypeVariable<?> variable -> getRawType(variable.getBounds()[0]);
            case WildcardType wildcard -> getRawType(wildcard.getUpperBounds()[0]);
            default -> throw new IllegalArgumentException("Unsupported type " + type);
        };
    }
}

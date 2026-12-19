package io.github.piscescup.pcommon.lang.enums;

import java.util.Optional;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Utility methods for looking up {@link Enum} constants by declared name or
 * ordinal position without throwing on missing values.
 *
 * <p>Every method validates the supplied {@code Class} token first: a
 * {@code null} {@code type} throws {@link NullPointerException}, and a non-enum
 * class throws {@link IllegalArgumentException}. When looking up a {@code null}
 * name, an unknown name, or an out-of-range ordinal, methods return
 * {@link Optional#empty()}.
 *
 * <p>Case-insensitive lookup ({@link #findByNameIgnoreCase(Class, String)})
 * prefers an exact {@link Enum#name()} match and otherwise returns the first
 * match in declaration order.
 *
 * <pre>{@code
 * Optional<Thread.State> exact =
 *     EnumUtils.findByName(Thread.State.class, "RUNNABLE");
 * Optional<Thread.State> ignoreCase =
 *     EnumUtils.findByNameIgnoreCase(Thread.State.class, "runnable");
 * Optional<Thread.State> byIndex =
 *     EnumUtils.findByOrdinal(Thread.State.class, 0);
 * }</pre>
 *
 * <p>This class cannot be instantiated, holds no mutable state, and is thread-safe.
 *
 * @apiNote For an enum constant with its own constant-specific class body,
 * {@code constant.getClass().isEnum()} returns {@code false}; pass
 * {@link Enum#getDeclaringClass()} instead.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class EnumUtils {
    private EnumUtils() {
    }

    /**
     * Matches the exact {@link Enum#name()} of a constant.
     *
     * @param type the declaring enum class
     * @param name the name, possibly null
     * @param <E>  the enum type
     * @return the matching constant, if present
     * @throws NullPointerException     if type is null
     * @throws IllegalArgumentException if type is not an enum declaration
     */
    public static <E extends Enum<E>> Optional<E> findByName(Class<E> type, String name) {
        requireEnumType(type);
        if (name == null) return Optional.empty();
        try {
            return Optional.of(Enum.valueOf(type, name));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    /**
     * Prefers an exact match and otherwise selects the first case-insensitive
     * match in declaration order.
     *
     * @param type the declaring enum class
     * @param name the name, possibly null
     * @param <E>  the enum type
     * @return the matching constant, if present
     * @throws NullPointerException     if type is null
     * @throws IllegalArgumentException if type is not an enum declaration
     */
    public static <E extends Enum<E>> Optional<E> findByNameIgnoreCase(Class<E> type, String name) {
        requireEnumType(type);
        if (name == null) return Optional.empty();
        E first = null;
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equals(name)) return Optional.of(constant);
            if (first == null && constant.name().equalsIgnoreCase(name)) first = constant;
        }
        return Optional.ofNullable(first);
    }

    /**
     * Looks up a constant by its zero-based position. Ordinals can change when
     * constants are reordered and should only be used within a known declaration.
     *
     * @param type    the declaring enum class
     * @param ordinal the position
     * @param <E>     the enum type
     * @return the corresponding constant, if present
     * @throws NullPointerException     if type is null
     * @throws IllegalArgumentException if type is not an enum declaration
     */
    public static <E extends Enum<E>> Optional<E> findByOrdinal(Class<E> type, int ordinal) {
        requireEnumType(type);
        E[] values = type.getEnumConstants();
        return ordinal < 0 || ordinal >= values.length ? Optional.empty() : Optional.of(values[ordinal]);
    }

    private static void requireEnumType(Class<?> type) {
        requireNonNull(type, "type");
        if (!type.isEnum()) throw new IllegalArgumentException(type.getName() + " is not an enum type");
    }
}

package io.github.piscescup.pcommon.lang.reflect;

import static io.github.piscescup.pcommon.lang.validation.ArgumentValidation.requiresNotBlank;

/**
 * An immutable, thread-safe {@link AccessorRef} that identifies a zero-argument
 * method by its exact name.
 *
 * <p>Construction validates only that {@code name} is non-null and not blank
 * (throwing {@link IllegalArgumentException} otherwise); the name is stored
 * verbatim without trimming, and no class lookup or access check is performed
 * until resolution. This record retains no target class, object reference, or
 * access permission.
 *
 * <p>During resolution through {@link AccessorRef}, the name is matched
 * literally (so {@code "name"} and {@code "getName"} are distinct), and only
 * non-{@code void}, zero-argument, non-caller-sensitive methods are accepted.
 * Resolved instance methods preserve normal virtual dispatch on the runtime
 * target object. Value-based {@code equals}, {@code hashCode}, and
 * {@code toString} are derived from {@code name}.
 *
 * <pre>{@code
 * MethodRef ref = new MethodRef("length");
 * Accessor<String, Integer> length = ref.resolve(String.class, int.class);
 * int size = length.get("hello"); // 5
 * }</pre>
 *
 * @param name the method name, without parentheses
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see AccessorRef#method(String)
 * @since 1.0.0
 */
public record MethodRef(String name) implements AccessorRef {
    /**
     * Validates the name without looking up a zero-argument method.
     *
     * @param name the exact method name
     * @throws IllegalArgumentException if {@code name} is null or blank
     */
    public MethodRef {
        requiresNotBlank(name, "Method name must not be blank");
    }
}

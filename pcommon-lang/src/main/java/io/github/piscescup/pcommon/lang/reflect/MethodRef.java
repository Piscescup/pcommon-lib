package io.github.piscescup.pcommon.lang.reflect;

import static io.github.piscescup.pcommon.lang.validation.ArgumentValidation.requiresNotBlank;

/**
 * An immutable reference to a zero-argument method by its exact name.
 * Resolution accepts only methods returning a value. The name is used
 * literally, so {@code "name"} and {@code "getName"} are distinct.
 * Instance methods retain normal virtual dispatch.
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

package io.github.piscescup.pcommon.lang.reflect;

/**
 * Selects how an {@link AccessorRef} looks up and obtains access to fields and
 * zero-argument methods during resolution.
 *
 * <p>The policy is evaluated once at resolution time. A resolved
 * {@link Accessor} or {@link java.util.function.Supplier} retains the linked
 * handle and whatever access was granted when it was resolved.
 *
 * <p>Both policies reject caller-sensitive methods and report lookup or access
 * failures as {@link IllegalArgumentException}.
 *
 * <pre>{@code
 * Accessor<String, Integer> len = AccessorRef.method("length")
 *     .resolve(String.class, int.class, AccessPolicy.PUBLIC);
 * Accessor<MyType, String> internal = AccessorRef.field("token")
 *     .resolve(MyType.class, String.class, AccessPolicy.DECLARED);
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see AccessorRef
 * @since 1.0.0
 */
public enum AccessPolicy {
    /**
     * Searches public members, including inherited ones. A public supertype
     * can supply a virtual method even for a non-public implementation.
     * Public types in unconditionally exported packages are accessible even if this library's
     * module does not read the declaring module. This is the default policy.
     */
    PUBLIC,

    /**
     * Searches the target class and then its superclasses for the closest
     * declaration, including non-public members. If none is found, public
     * lookup also considers inherited interface members. A declaration that
     * cannot be read through a public type must permit
     * {@link java.lang.reflect.AccessibleObject#trySetAccessible()}.
     * Module boundaries can prevent access.
     */
    DECLARED
}

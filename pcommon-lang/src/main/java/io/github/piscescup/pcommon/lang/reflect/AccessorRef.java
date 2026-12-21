package io.github.piscescup.pcommon.lang.reflect;

import java.util.function.Supplier;

/**
 * A field or zero-argument method name that can be resolved against different
 * classes. A reference stores no target, class or access permissions. Resolve
 * once and reuse the returned reader for any number of reads.
 *
 * <pre>{@code
 * AccessorRef ref = AccessorRef.method("length");
 * Accessor<String, Integer> length = ref.resolve(String.class, int.class);
 * int size = length.get("Alice");  // 5
 *
 * Supplier<Integer> max = AccessorRef.field("MAX_VALUE")
 *         .resolveStatic(Integer.class, Integer.class);
 * }</pre>
 *
 * <p>Resolution validates the member, access mode and declared result type
 * without reading a value. By default only accessible public members are
 * considered. Pass {@link AccessPolicy#DECLARED} explicitly to include
 * non-public declarations. Both policies reject caller-sensitive methods
 * such as {@link java.lang.invoke.MethodHandles#lookup()} at resolution
 * time because they would run with the resolver's caller identity.
 *
 * <p>Typed resolution compares erased types after boxing primitives. A reader
 * of {@code int} can return {@code Integer} or {@code Number}. A member
 * declared as {@code Object} requires an explicit per-value check to narrow
 * it, for example {@code ref.resolve(type).checked(String.class)}.
 *
 * <p>Instance readers reject null targets. Null results are preserved. A
 * runtime exception or error thrown by a method propagates to the caller.
 * A checked exception is wrapped in an {@link AccessorReadException} with
 * the original exception as its cause. An {@link InterruptedException}
 * also restores the current thread's interrupt status.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public sealed interface AccessorRef permits FieldRef, MethodRef {
    /**
     * Returns the exact member name used for lookup.
     *
     * @return the name supplied at construction
     */
    String name();

    /**
     * Describes a field read. Choose instance or static access at resolution.
     *
     * @param name the exact field name
     * @return an unresolved field reference
     * @throws IllegalArgumentException if {@code name} is null or blank
     */
    static AccessorRef field(String name) {
        return new FieldRef(name);
    }

    /**
     * Describes a zero-argument method call. Resolution rejects void methods.
     *
     * @param name the exact method name without parentheses
     * @return an unresolved method reference
     * @throws IllegalArgumentException if {@code name} is null or blank
     */
    static AccessorRef method(String name) {
        return new MethodRef(name);
    }

    /**
     * Resolves a public instance member without restricting its result type.
     *
     * @param targetType the class or interface to search
     * @param <T>        the target type
     * @return a reusable instance reader
     * @throws NullPointerException     if {@code targetType} is null
     * @throws IllegalArgumentException if the member is missing, inaccessible, static or void
     */
    default <T> Accessor<T, ?> resolve(Class<T> targetType) {
        return resolve(targetType, Object.class);
    }

    /**
     * Resolves a public instance member and checks its declared result type.
     *
     * @param targetType the class or interface to search
     * @param resultType the required result type or a supertype of the declared result
     * @param <T>        the target type
     * @param <V>        the result type
     * @return a reusable instance reader
     * @throws NullPointerException     if either argument is null
     * @throws IllegalArgumentException if the member is missing, inaccessible, static,
     *                                  void or incompatible with {@code resultType}
     */
    default <T, V> Accessor<T, V> resolve(Class<T> targetType, Class<V> resultType) {
        return resolve(targetType, resultType, AccessPolicy.PUBLIC);
    }

    /**
     * Resolves an instance member with an explicit lookup policy. Use
     * {@code Object.class} to accept any non-void result type.
     *
     * @param targetType the class or interface to search
     * @param resultType the required result type after boxing
     * @param policy     the member lookup and access policy
     * @param <T>        the target type
     * @param <V>        the result type
     * @return a reusable instance reader
     * @throws NullPointerException     if any argument is null
     * @throws IllegalArgumentException if the member is missing, inaccessible, static,
     *                                  void or incompatible with {@code resultType}
     */
    default <T, V> Accessor<T, V> resolve(Class<T> targetType, Class<V> resultType, AccessPolicy policy) {
        return AccessorResolver.instance(this, targetType, resultType, policy);
    }

    /**
     * Resolves a public static member without restricting its result type.
     *
     * @param targetType the class or interface to search
     * @return a supplier that reads the member on each call
     * @throws NullPointerException     if {@code targetType} is null
     * @throws IllegalArgumentException if the member is missing, inaccessible, non-static or void
     */
    default Supplier<?> resolveStatic(Class<?> targetType) {
        return resolveStatic(targetType, Object.class);
    }

    /**
     * Resolves a public static member and checks its declared result type.
     *
     * @param targetType the class or interface to search
     * @param resultType the required result type after boxing
     * @param <V>        the result type
     * @return a supplier that reads the member on each call
     * @throws NullPointerException     if either argument is null
     * @throws IllegalArgumentException if the member is missing, inaccessible, non-static,
     *                                  void or incompatible with {@code resultType}
     */
    default <V> Supplier<V> resolveStatic(Class<?> targetType, Class<V> resultType) {
        return resolveStatic(targetType, resultType, AccessPolicy.PUBLIC);
    }

    /**
     * Resolves a static member with an explicit lookup policy. Use
     * {@code Object.class} to accept any non-void result type.
     *
     * @param targetType the class or interface to search
     * @param resultType the required result type after boxing
     * @param policy     the member lookup and access policy
     * @param <V>        the result type
     * @return a supplier that reads the member on each call
     * @throws NullPointerException     if any argument is null
     * @throws IllegalArgumentException if the member is missing, inaccessible, non-static,
     *                                  void or incompatible with {@code resultType}
     */
    default <V> Supplier<V> resolveStatic(Class<?> targetType, Class<V> resultType, AccessPolicy policy) {
        return AccessorResolver.staticReader(this, targetType, resultType, policy);
    }

    /**
     * Resolves a public instance member when the target class is known only
     * at runtime. Each read casts its input to that class before accessing it.
     *
     * <pre>{@code
     * Class<?> type = String.class;
     * Object value = "Alice";
     * var length = AccessorRef.method("length").resolveForObjects(type, Integer.class);
     * int size = length.get(value);
     * }</pre>
     *
     * @param targetType the class or interface required of every target
     * @param resultType the required result type after boxing
     * @param <T>        the captured target type
     * @param <V>        the result type
     * @return a reader that throws {@link ClassCastException} for an incompatible target
     * @throws NullPointerException     if either argument is null
     * @throws IllegalArgumentException if the member is missing, inaccessible, static,
     *                                  void or incompatible with {@code resultType}
     */
    default <T, V> Accessor<Object, V> resolveForObjects(Class<T> targetType, Class<V> resultType) {
        return resolveForObjects(targetType, resultType, AccessPolicy.PUBLIC);
    }

    /**
     * Resolves an instance member with runtime target checks and an explicit lookup policy.
     *
     * @param targetType the class or interface required of every target
     * @param resultType the required result type after boxing
     * @param policy     the member lookup and access policy
     * @param <T>        the captured target type
     * @param <V>        the result type
     * @return a reader that throws {@link ClassCastException} for an incompatible target
     * @throws NullPointerException     if any argument is null
     * @throws IllegalArgumentException if the member is missing, inaccessible, static,
     *                                  void or incompatible with {@code resultType}
     */
    default <T, V> Accessor<Object, V> resolveForObjects(
        Class<T> targetType, Class<V> resultType, AccessPolicy policy) {
        return resolve(targetType, resultType, policy).compose(targetType::cast);
    }
}

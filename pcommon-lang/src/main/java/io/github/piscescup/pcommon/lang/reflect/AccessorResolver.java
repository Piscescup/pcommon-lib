package io.github.piscescup.pcommon.lang.reflect;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.*;
import java.util.function.Supplier;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Resolves a member and checks access once per reader. Handles stay local to
 * that reader, including any access granted through a declared lookup.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class AccessorResolver {
    // A caller-sensitive method must never inherit the resolver's own lookup privileges.
    private static final MethodHandles.Lookup LOOKUP =
        MethodHandles.lookup().dropLookupMode(MethodHandles.Lookup.PRIVATE);

    private AccessorResolver() {
    }

    static <T, V> Accessor<T, V> instance(AccessorRef ref, Class<T> owner, Class<V> resultType, AccessPolicy policy) {
        Class<V> boxed = ClassUtils.boxed(requireNonNull(resultType, "resultType"));
        MethodHandle handle = link(ref, owner, boxed, policy, false);
        return reader(owner, ref.name(), boxed, handle);
    }

    /**
     * Links the exact public instance field or getter selected by property
     * discovery, preserving the access checks of the default lookup.
     *
     * @param owner  the inspected type
     * @param member the selected field or zero-argument method
     * @param <T>    the target type
     * @return a reader for the selected declaration
     * @throws IllegalAccessException if the member cannot be linked
     */
    static <T> Accessor<T, ?> instance(Class<T> owner, Member member) throws IllegalAccessException {
        return reader(owner, member.getName(), Object.class, unreflect(member));
    }

    private static <T, V> Accessor<T, V> reader(Class<T> owner, String name, Class<V> boxed, MethodHandle handle) {
        return target -> {
            requireNonNull(target, "target");
            try {
                return boxed.cast(handle.invoke(target));
            } catch (Throwable failure) {
                throw readFailure(owner, name, failure);
            }
        };
    }

    static <V> Supplier<V> staticReader(AccessorRef ref, Class<?> owner, Class<V> resultType, AccessPolicy policy) {
        Class<V> boxed = ClassUtils.boxed(requireNonNull(resultType, "resultType"));
        MethodHandle handle = link(ref, owner, boxed, policy, true);
        return () -> {
            try {
                return boxed.cast(handle.invoke());
            } catch (Throwable failure) {
                throw readFailure(owner, ref.name(), failure);
            }
        };
    }

    private static MethodHandle link(AccessorRef ref, Class<?> owner, Class<?> expected,
                                     AccessPolicy policy, boolean staticAccess) {
        requireNonNull(owner, "targetType");
        requireNonNull(policy, "policy");
        String label = owner.getTypeName() + "#" + ref.name();
        try {
            Member member = switch (ref) {
                case FieldRef field -> findField(owner, field.name(), policy);
                case MethodRef method -> findMethod(owner, method.name(), policy);
            };
            if (Modifier.isStatic(member.getModifiers()) != staticAccess) {
                throw new IllegalArgumentException("Expected " + (staticAccess ? "static" : "instance")
                    + " member " + label);
            }
            if (policy == AccessPolicy.DECLARED && !((AccessibleObject) member).trySetAccessible()) {
                throw new IllegalAccessException("Cannot enable access to " + member);
            }
            MethodHandle handle = unreflect(member);
            Class<?> declared = handle.type().returnType();
            if (declared == void.class || !expected.isAssignableFrom(ClassUtils.boxed(declared))) {
                throw new IllegalArgumentException(label + " returns " + declared.getTypeName()
                    + ", expected " + expected.getTypeName());
            }
            return handle;
        } catch (ReflectiveOperationException | SecurityException failure) {
            throw new IllegalArgumentException("Cannot resolve " + label + " with " + policy + " access", failure);
        }
    }

    private static MethodHandle unreflect(Member member) throws IllegalAccessException {
        // A named consumer reads this library, but the library normally has no
        // read edge back to the consumer. Public lookup honors unqualified exports.
        var declaringModule = member.getDeclaringClass().getModule();
        var lookup = AccessorResolver.class.getModule().canRead(declaringModule)
            ? LOOKUP : MethodHandles.publicLookup();
        return member instanceof Field field
            ? lookup.unreflectGetter(field) : lookup.unreflect((Method) member);
    }

    private static Field findField(Class<?> owner, String name, AccessPolicy policy) throws NoSuchFieldException {
        if (policy == AccessPolicy.DECLARED) {
            var field = FieldUtils.findField(owner, name);
            if (field.isPresent()) return field.get();
        }
        return owner.getField(name);
    }

    private static Method findMethod(Class<?> owner, String name, AccessPolicy policy) throws NoSuchMethodException {
        if (policy == AccessPolicy.DECLARED) {
            for (Class<?> type = owner; type != null; type = type.getSuperclass()) {
                try {
                    return type.getDeclaredMethod(name);
                } catch (NoSuchMethodException ignored) {
                    // Continue with the superclass, then fall back to public interface methods.
                }
            }
        }
        return owner.getMethod(name);
    }

    private static RuntimeException readFailure(Class<?> owner, String name, Throwable failure) {
        if (failure instanceof RuntimeException runtime) return runtime;
        if (failure instanceof Error error) throw error;
        if (failure instanceof InterruptedException) Thread.currentThread().interrupt();
        return new IllegalStateException("Cannot read " + owner.getTypeName() + "#" + name, failure);
    }
}

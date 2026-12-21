package io.github.piscescup.pcommon.lang.reflect;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.*;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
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
    // PUBLIC must not inherit the resolver's package or module access.
    private static final MethodHandles.Lookup LOOKUP =
        MethodHandles.lookup().dropLookupMode(MethodHandles.Lookup.MODULE);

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
     * @param policy the access policy for the reader
     * @param <T>    the target type
     * @return a reader for the selected declaration
     * @throws IllegalAccessException if the member cannot be linked
     */
    static <T> Accessor<T, ?> instance(Class<T> owner, Member member, AccessPolicy policy)
        throws IllegalAccessException {
        return reader(owner, member.getName(), Object.class, linkMember(owner, member, policy));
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
            MethodHandle handle = linkMember(owner, member, policy);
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

    private static MethodHandles.Lookup lookup(Class<?> type) {
        // A named consumer reads this library, but the library normally has no
        // read edge back to the consumer. Public lookup honors unqualified exports.
        return AccessorResolver.class.getModule().canRead(type.getModule())
            ? LOOKUP : MethodHandles.publicLookup();
    }

    private static MethodHandle linkMember(Class<?> owner, Member member, AccessPolicy policy)
        throws IllegalAccessException {
        var declaration = (AccessibleObject) member;
        var lookup = lookup(member.getDeclaringClass());
        if (policy == AccessPolicy.DECLARED && declaration.trySetAccessible()) {
            try {
                return unreflect(lookup, member);
            } finally {
                // Property.source() exposes the declaration, never its temporary access.
                declaration.setAccessible(false);
            }
        }
        if (!Modifier.isPublic(member.getModifiers())) throw new IllegalAccessException("Cannot access " + member);
        try {
            lookup.accessClass(member.getDeclaringClass());
        } catch (IllegalAccessException inaccessible) {
            return publicView(owner, member, inaccessible);
        }
        // A caller-sensitive method on an accessible class must still fail here.
        return unreflect(lookup, member);
    }

    private static MethodHandle unreflect(MethodHandles.Lookup lookup, Member member) throws IllegalAccessException {
        return member instanceof Field field
            ? lookup.unreflectGetter(field) : lookup.unreflect((Method) member);
    }

    // The class used to reference an inherited public member can be accessible
    // even when its declaring class is not. A public interface also provides
    // virtual dispatch to a method overridden by a non-public implementation.
    private static MethodHandle publicView(Class<?> owner, Member member, IllegalAccessException inaccessible)
        throws IllegalAccessException {
        var pending = new ArrayDeque<Class<?>>();
        var seen = new HashSet<Class<?>>();
        pending.add(owner);
        Class<?> declared = member instanceof Method method ? method.getReturnType() : ((Field) member).getType();
        MethodHandle best = null;
        while (!pending.isEmpty()) {
            var type = pending.remove();
            if (!seen.add(type)) continue;
            if (type.getSuperclass() != null) pending.add(type.getSuperclass());
            Collections.addAll(pending, type.getInterfaces());
            if (!Modifier.isPublic(type.getModifiers()) || type == member.getDeclaringClass()) continue;
            try {
                var handle = throughPublicType(type, member);
                if (handle == null) continue;
                Class<?> result = handle.type().returnType();
                if (result == declared) return handle;
                if (best == null || best.type().returnType().isAssignableFrom(result)) best = handle;
            } catch (ReflectiveOperationException ignored) {
                // This type either lacks the member or does not export it to us.
            }
        }
        if (best == null) throw inaccessible;
        // Keep the selected override's covariant return type for typed resolution.
        return best.asType(best.type().changeReturnType(declared));
    }

    private static MethodHandle throughPublicType(Class<?> type, Member member) throws ReflectiveOperationException {
        var lookup = lookup(type);
        String name = member.getName();
        // Neither fields nor static methods dispatch virtually. A hidden
        // declaration with the same name must never be substituted.
        if (member instanceof Field field) {
            if (!field.equals(type.getField(name))) return null;
            return Modifier.isStatic(field.getModifiers())
                ? lookup.findStaticGetter(type, name, field.getType())
                : lookup.findGetter(type, name, field.getType());
        }
        Method method = (Method) member;
        Method candidate = type.getMethod(name);
        Class<?> result = candidate.getReturnType();
        if (Modifier.isStatic(method.getModifiers())) {
            if (!method.equals(candidate)) return null;
            return lookup.findStatic(type, name, MethodType.methodType(result));
        }
        if (Modifier.isStatic(candidate.getModifiers()) || !result.isAssignableFrom(method.getReturnType())) return null;
        return lookup.findVirtual(type, name, MethodType.methodType(result));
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
        return new AccessorReadException(owner, name, failure);
    }
}

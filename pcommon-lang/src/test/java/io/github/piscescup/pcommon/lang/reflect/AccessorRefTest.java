package io.github.piscescup.pcommon.lang.reflect;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class AccessorRefTest {
    public record User(String name, int age) {
    }

    public interface Label {
        String DEFAULT = "default";

        default String label() {
            return DEFAULT;
        }
    }

    public static class Parent {
        public String id = "parent";
        public int count;
        private final String secret = "hidden";

        public String description() {
            return "parent";
        }

        private String token() {
            return secret;
        }
    }

    public static final class Child extends Parent implements Label {
        public String id = "child";
        private static final String KEY = "private key";

        @Override
        public String description() {
            return "child";
        }

        private static String key() {
            return KEY;
        }
    }

    @Test
    void referencesHaveValueSemanticsAndDoNotNeedAnOwner() {
        var field = AccessorRef.field("futureMember");
        var method = AccessorRef.method("futureMember");
        assertEquals("futureMember", field.name());
        assertEquals("futureMember", method.name());
        assertEquals(new FieldRef("futureMember"), field);
        assertEquals(new MethodRef("futureMember"), method);
        assertNotEquals(field, method);
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.field(null));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.field("  "));
        assertThrows(IllegalArgumentException.class, () -> new MethodRef(null));
        assertThrows(IllegalArgumentException.class, () -> new MethodRef(""));
    }

    @Test
    void resolvesOnceAndReadsMultipleTargetsAndCurrentValues() {
        var count = AccessorRef.field("count");
        Accessor<Parent, Integer> boxed = count.resolve(Parent.class, int.class);
        Accessor<Parent, Number> number = count.resolve(Parent.class, Number.class);
        Accessor<Parent, ?> unknown = count.resolve(Parent.class);
        var first = new Parent();
        var second = new Child();
        first.count = 12;
        second.count = 21;
        assertEquals(List.of(12, 21), List.of(first, second).stream().map(boxed).toList());
        var bound = number.bind(first);
        first.count = 13;
        assertEquals(13, bound.get());
        assertEquals(13, unknown.get(first));
        assertThrows(NullPointerException.class, () -> boxed.get(null));
    }

    @Test
    void distinguishesRecordMethodsFromBackingFields() {
        var user = new User(null, 31);
        var method = AccessorRef.method("name");
        assertNull(method.resolve(User.class, String.class).get(user));
        assertEquals("guest", method.resolve(User.class, String.class).orElse("guest").get(user));
        assertEquals(31, AccessorRef.method("age").resolve(User.class, Integer.class).get(user));
        var field = AccessorRef.field("age");
        assertThrows(IllegalArgumentException.class, () -> field.resolve(User.class));
        assertEquals(31, field.resolve(User.class, int.class, AccessPolicy.DECLARED).get(user));
        assertThrows(IllegalArgumentException.class, () -> field.resolve(User.class));
    }

    @Test
    void selectsFieldsByOwnerAndMethodsByVirtualDispatch() {
        var child = new Child();
        var id = AccessorRef.field("id");
        var description = AccessorRef.method("description");
        assertEquals("parent", id.resolve(Parent.class, String.class).get(child));
        assertEquals("child", id.resolve(Child.class, String.class).get(child));
        assertEquals("child", description.resolve(Parent.class, String.class).get(child));
        assertEquals("child", description.resolve(Child.class, String.class).get(child));
        assertEquals(0, AccessorRef.field("count").resolve(Child.class, Integer.class).get(child));
        assertEquals("default", AccessorRef.method("label").resolve(Child.class).get(child));
    }

    @Test
    void declaredLookupIncludesAncestorsAndInheritedInterfaceMembers() {
        var child = new Child();
        var secret = AccessorRef.field("secret");
        var token = AccessorRef.method("token");
        assertThrows(IllegalArgumentException.class, () -> secret.resolve(Child.class));
        assertThrows(IllegalArgumentException.class, () -> token.resolve(Child.class));
        assertEquals("hidden", secret.resolve(Child.class, String.class, AccessPolicy.DECLARED).get(child));
        assertEquals("hidden", token.resolve(Child.class, String.class, AccessPolicy.DECLARED).get(child));
        assertEquals("default", AccessorRef.field("DEFAULT")
            .resolveStatic(Child.class, String.class, AccessPolicy.DECLARED).get());
        assertEquals("default", AccessorRef.method("label")
            .resolve(Child.class, String.class, AccessPolicy.DECLARED).get(child));
    }

    @Test
    void explicitPolicyAlsoGovernsStaticReaders() {
        var field = AccessorRef.field("KEY");
        var method = AccessorRef.method("key");
        assertThrows(IllegalArgumentException.class, () -> field.resolveStatic(Child.class));
        assertThrows(IllegalArgumentException.class, () -> method.resolveStatic(Child.class));
        assertEquals("private key", field.resolveStatic(Child.class, String.class, AccessPolicy.DECLARED).get());
        assertEquals("private key", method.resolveStatic(Child.class, String.class, AccessPolicy.DECLARED).get());
    }

    @Test
    void resolvesPublicApiOnInaccessibleJdkDeclarationsUnderEitherPolicy() {
        var entry = Map.entry("key", "value");
        var keys = ConcurrentHashMap.newKeySet();
        for (var policy : AccessPolicy.values()) {
            var empty = AccessorRef.method("isEmpty").resolve(ConcurrentHashMap.KeySetView.class, boolean.class, policy);
            assertTrue(empty.get(keys));
            var key = AccessorRef.method("getKey").resolveForObjects(entry.getClass(), Object.class, policy);
            assertEquals("key", key.get(entry));
            assertThrows(ClassCastException.class, () -> key.get(new java.util.AbstractMap.SimpleEntry<>("a", "b")));
        }
    }

    private static class InternalBase {
        public int number = 3;
        public static int count = 5;

        public final int getNumber() {
            return number + 1;
        }

        public static int total() {
            return count + 1;
        }
    }

    public static class Published extends InternalBase {
    }

    @Test
    void inheritedPublicMethodsAndFieldsCanBeLinkedThroughThePublishedTypeOnly() {
        var target = new Published();
        for (var policy : AccessPolicy.values()) {
            assertEquals(3, AccessorRef.field("number").resolve(Published.class, int.class, policy).get(target));
            assertEquals(4, AccessorRef.method("getNumber").resolve(Published.class, int.class, policy).get(target));
            assertEquals(5, AccessorRef.field("count").resolveStatic(Published.class, int.class, policy).get());
            assertEquals(6, AccessorRef.method("total").resolveStatic(Published.class, int.class, policy).get());
        }
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.field("number").resolve(InternalBase.class));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.method("total").resolveStatic(InternalBase.class));
        assertTrue(PropertyUtils.getReadableProperties(InternalBase.class).isEmpty());
    }

    @Test
    void thePublicViewMustNotSubstituteHiddenFieldsOrStaticMethods() {
        class Hidden extends Published {
            public int number = 7;
            public static int count = 8;

            public static int total() {
                return 9;
            }
        }
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.field("number").resolve(Hidden.class));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.field("count").resolveStatic(Hidden.class));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.method("total").resolveStatic(Hidden.class));
        assertEquals(7, AccessorRef.field("number").resolve(Hidden.class, int.class, AccessPolicy.DECLARED).get(new Hidden()));
        assertEquals(9, AccessorRef.method("total").resolveStatic(Hidden.class, int.class, AccessPolicy.DECLARED).get());
    }

    @Test
    void refusesToBindCallerSensitiveMethodsToTheResolver() {
        var lookup = AccessorRef.method("lookup");
        for (var policy : AccessPolicy.values()) {
            var failure = assertThrows(IllegalArgumentException.class,
                () -> lookup.resolveStatic(MethodHandles.class, MethodHandles.Lookup.class, policy));
            assertInstanceOf(IllegalAccessException.class, failure.getCause());
        }
    }

    @Test
    void declaredLookupRespectsModuleOpenness() {
        // AbstractList.modCount is a protected instance field in java.base.
        var modCount = AccessorRef.field("modCount");
        var owner = AbstractList.class;
        if (owner.getModule().isOpen(owner.getPackageName(), AccessorRef.class.getModule())) {
            var reader = modCount.resolveForObjects(owner, int.class, AccessPolicy.DECLARED);
            assertEquals(0, reader.get(new ArrayList<>()));
        } else {
            var failure = assertThrows(IllegalArgumentException.class,
                () -> modCount.resolveForObjects(owner, int.class, AccessPolicy.DECLARED));
            assertInstanceOf(IllegalAccessException.class, failure.getCause());
            assertTrue(failure.getMessage().contains("AbstractList#modCount"));
        }
    }

    private static int initializations;

    public static final class Settings {
        public static int value = ++initializations;

        public static int next() {
            return ++value;
        }
    }

    @Test
    void resolutionDoesNotInitializeClassesOrReadStaticValues() {
        Supplier<?> value = AccessorRef.field("value").resolveStatic(Settings.class);
        Supplier<Integer> next = AccessorRef.method("next").resolveStatic(Settings.class, int.class);
        assertEquals(0, initializations);
        assertEquals(1, value.get());
        assertEquals(2, next.get());
        assertEquals(3, next.get());
        assertEquals(3, value.get());
        assertEquals(1, initializations);
    }

    @Test
    void checksDynamicTargetsWithTheRequestedClassEvenForInheritedMembers() {
        Class<?> runtimeClass = Child.class;
        Object child = new Child();
        Accessor<Object, Integer> count = AccessorRef.field("count").resolveForObjects(runtimeClass, int.class);
        assertEquals(0, count.get(child));
        assertThrows(ClassCastException.class, () -> count.get(new Parent()));
        assertThrows(ClassCastException.class, () -> count.get("unrelated"));
        assertThrows(NullPointerException.class, () -> count.get(null));
        var token = AccessorRef.method("token").resolveForObjects(runtimeClass, String.class, AccessPolicy.DECLARED);
        assertEquals("hidden", token.get(child));
        assertThrows(ClassCastException.class, () -> token.get(new Parent()));
    }

    public static final class Box {
        public Object content;
        private int reads;

        public Object value() {
            reads++;
            return content;
        }

        public void reset() {
            reads = 0;
        }
    }

    @Test
    void separatesDeclarationValidationFromRuntimeChecks() {
        var box = new Box();
        var ref = AccessorRef.method("value");
        var failure = assertThrows(IllegalArgumentException.class, () -> ref.resolve(Box.class, String.class));
        assertTrue(failure.getMessage().contains("Box#value"));
        assertTrue(failure.getMessage().contains("java.lang.String"));
        assertThrows(IllegalArgumentException.class,
            () -> AccessorRef.field("content").resolve(Box.class, String.class));
        Accessor<Box, String> value = ref.resolve(Box.class).checked(String.class);
        assertEquals(0, box.reads);
        assertNull(value.get(box));
        box.content = "ok";
        assertEquals("ok", value.get(box));
        box.content = 13;
        assertThrows(ClassCastException.class, () -> value.get(box));
        assertEquals(3, box.reads);
    }

    @Test
    void rejectsInvalidMembersModesAndReturnTypesAtResolution() {
        var missingField = assertThrows(IllegalArgumentException.class,
            () -> AccessorRef.field("missing").resolve(Parent.class));
        assertInstanceOf(NoSuchFieldException.class, missingField.getCause());
        assertTrue(missingField.getMessage().contains("Parent#missing"));
        var withParameters = assertThrows(IllegalArgumentException.class,
            () -> AccessorRef.method("substring").resolve(String.class));
        assertInstanceOf(NoSuchMethodException.class, withParameters.getCause());
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.method("reset").resolve(Box.class));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.method("next").resolve(Settings.class));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.method("name").resolveStatic(User.class));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.field("value").resolve(Settings.class));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.field("id").resolveStatic(Parent.class));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.field("count").resolve(Parent.class, long.class));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.method("next").resolveStatic(Settings.class, String.class));
    }

    @Test
    void rejectsNullResolutionArguments() {
        var ref = AccessorRef.method("name");
        assertThrows(NullPointerException.class, () -> ref.resolve(null));
        assertThrows(NullPointerException.class, () -> ref.resolve(User.class, null));
        assertThrows(NullPointerException.class, () -> ref.resolve(User.class, String.class, null));
        assertThrows(NullPointerException.class, () -> ref.resolveStatic(null));
        assertThrows(NullPointerException.class, () -> ref.resolveStatic(User.class, null));
        assertThrows(NullPointerException.class, () -> ref.resolveStatic(User.class, String.class, null));
        assertThrows(NullPointerException.class, () -> ref.resolveForObjects(null, String.class));
    }

    public static final class Failing {
        final RuntimeException runtime = new IllegalStateException("runtime");
        final Error error = new AssertionError("error");

        public String runtimeFailure() {
            throw runtime;
        }

        public String errorFailure() {
            throw error;
        }

        public static String checkedFailure() throws IOException {
            throw new IOException("checked");
        }

        public String interrupted() throws InterruptedException {
            throw new InterruptedException("stop");
        }
    }

    @Test
    void preservesRuntimeFailuresAndWrapsCheckedFailuresWithMemberContext() {
        var instance = new Failing();
        var runtime = AccessorRef.method("runtimeFailure").resolve(Failing.class, String.class);
        var error = AccessorRef.method("errorFailure").resolve(Failing.class);
        var checked = AccessorRef.method("checkedFailure").resolveStatic(Failing.class);
        assertSame(instance.runtime, assertThrows(IllegalStateException.class, () -> runtime.orElse("").get(instance)));
        assertSame(instance.error, assertThrows(AssertionError.class, () -> error.get(instance)));
        var failure = assertThrows(AccessorReadException.class, checked::get);
        assertTrue(failure.getMessage().contains("Failing#checkedFailure"));
        assertInstanceOf(IOException.class, failure.getCause());
        assertEquals("checked", failure.getCause().getMessage());
    }

    @Test
    void restoresTheInterruptFlagWhenWrappingAnInterruption() {
        var reader = AccessorRef.method("interrupted").resolve(Failing.class);
        try {
            var failure = assertThrows(IllegalStateException.class, () -> reader.get(new Failing()));
            assertInstanceOf(InterruptedException.class, failure.getCause());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}

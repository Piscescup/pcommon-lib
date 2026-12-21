package io.github.piscescup.pcommon.lang.reflect;

import io.github.piscescup.pcommon.lang.annotation.AnnotationUtils;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.classfile.ClassFile;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static java.lang.constant.ConstantDescs.CD_int;
import static org.junit.jupiter.api.Assertions.*;

class PropertyUtilsTest {
    @Retention(RetentionPolicy.RUNTIME)
    @interface Label {
        String value();
    }

    public static class User {
        private String name;
        private int reads;
        public int age;
        public boolean active;

        User(String name, int age) {
            this.name = name;
            this.age = age;
        }

        @Label("User name")
        public String getName() {
            reads++;
            return name;
        }

        public boolean isActive() {
            return true;
        }

        public boolean getActive() {
            throw new AssertionError("isActive wins");
        }

        public String fullName() {
            throw new AssertionError("ordinary method");
        }

        public String format() {
            throw new AssertionError("ordinary method");
        }
    }

    @Test
    void discoversTheExpectedPropertiesWithoutReadingValues() throws ReflectiveOperationException {
        var user = new User("Alice", 20);
        List<Property<User, ?>> properties = PropertyUtils.getReadableProperties(User.class);
        assertEquals(List.of("active", "age", "name"), properties.stream().map(Property::name).toList());
        assertEquals(0, user.reads);
        assertEquals(User.class.getMethod("isActive"), properties.getFirst().source());
        assertEquals(User.class.getField("age"), properties.get(1).source());
        assertEquals(User.class.getMethod("getName"), properties.getLast().source());
        assertEquals(List.of(true, 20, "Alice"), properties.stream().map(p -> p.get(user)).toList());
        assertEquals(1, user.reads);
        assertThrows(UnsupportedOperationException.class, properties::clear);
    }

    @Test
    void readsCurrentValuesAsAnAccessorAndPreservesTheDeclarationForNulls() {
        var user = new User(null, 7);
        var name = PropertyUtils.findProperty(User.class, "name").orElseThrow();
        assertEquals("User name", AnnotationUtils.findAnnotation(name.source(), Label.class).orElseThrow().value());
        assertEquals(String.class, name.genericType());
        assertEquals(0, user.reads);
        assertNull(name.get(user));
        assertEquals("guest", name.checked(String.class).orElse("guest").get(user));
        user.name = "Alice";
        assertEquals(List.of("Alice", "Bob"), List.of(user, new User("Bob", 9)).stream().map(name).toList());
        assertEquals(3, user.reads);
        assertThrows(NullPointerException.class, () -> name.get(null));

        var age = PropertyUtils.findProperty(User.class, "age").orElseThrow();
        assertEquals(int.class, age.rawType());
        var bound = age.bind(user);
        assertEquals(7, bound.get());
        user.age++;
        assertEquals(8, bound.get());
    }

    @Test
    void lookupUsesOnlyTheExactLogicalName() {
        for (String name : List.of("Name", "getName", "isActive", "fullName", "format", "class", "reads", "")) {
            assertTrue(PropertyUtils.findProperty(User.class, name).isEmpty(), name);
        }
        assertTrue(PropertyUtils.getReadableProperties(Object.class).isEmpty());
        assertTrue(PropertyUtils.getReadableProperties(int.class).isEmpty());
        assertThrows(NullPointerException.class, () -> PropertyUtils.getReadableProperties(null));
        assertThrows(NullPointerException.class, () -> PropertyUtils.findProperty(null, "name"));
        assertThrows(NullPointerException.class, () -> PropertyUtils.findProperty(User.class, null));
    }

    public record Entry(@Label("Tags") List<String> tags, int id, boolean ready) {
        @Override
        public int id() {
            return id + 1;
        }

        public int getId() {
            throw new AssertionError("component wins");
        }

        public boolean isReady() {
            throw new AssertionError("component wins");
        }

        public String getTitle() {
            return "title";
        }

        public int getCount() {
            return tags.size();
        }
    }

    @Test
    void preservesComponentOrderAndUsesTheRecordAccessorBeforeGetters() {
        var entry = new Entry(List.of("one", "two"), 10, true);
        var properties = PropertyUtils.getReadableProperties(Entry.class);
        assertEquals(List.of("tags", "id", "ready", "count", "title"),
            properties.stream().map(Property::name).toList());
        assertEquals(List.of(entry.tags(), 11, true, 2, "title"),
            properties.stream().map(p -> p.get(entry)).toList());

        var tags = PropertyUtils.findProperty(Entry.class, "tags").orElseThrow();
        var component = assertInstanceOf(RecordComponent.class, tags.source());
        assertEquals("tags", component.getName());
        assertEquals("Tags", component.getAnnotation(Label.class).value());
        assertEquals(new TypeReference<List<String>>() {
        }.getType(), tags.genericType());
        assertEquals(List.class, tags.rawType());
        assertNull(tags.get(new Entry(null, 1, false)));
    }

    public record LiteralNames(boolean isActive, int getId) {
    }

    @Test
    void getterShapedComponentsDoNotProduceAliases() {
        assertEquals(List.of("isActive", "getId"), PropertyUtils.getReadableProperties(LiteralNames.class)
            .stream().map(Property::name).toList());
        assertTrue(PropertyUtils.findProperty(LiteralNames.class, "active").isEmpty());
        assertTrue(PropertyUtils.findProperty(LiteralNames.class, "id").isEmpty());
    }

    public static class Naming {
        public static int counter;
        private int score;

        public static String getGlobal() {
            return "static";
        }

        public String getURL() {
            return "url";
        }

        public int getX() {
            return 1;
        }

        public boolean isOK() {
            return true;
        }

        public int score() {
            return score;
        }

        public int get() {
            return 0;
        }

        public boolean is() {
            return false;
        }

        public Boolean isBoxed() {
            return true;
        }

        public int getAt(int index) {
            return index;
        }

        public void getNothing() {
        }

        public boolean island() {
            return true;
        }

        public String getaway() {
            return "holiday";
        }

        protected int getInternal() {
            return -1;
        }
    }

    @Test
    void acceptsStandardGettersAndAcronymsOnly() {
        var properties = PropertyUtils.getReadableProperties(Naming.class);
        assertEquals(List.of("OK", "URL", "x"), properties.stream().map(Property::name).toList());
        assertEquals(List.of(true, "url", 1), properties.stream().map(p -> p.get(new Naming())).toList());
    }

    @Test
    void ignoresPublicSyntheticFieldsAndGettersInGeneratedClasses() throws IllegalAccessException {
        // Java source has no modifier for a public synthetic member.
        var bean = ClassDesc.of(PropertyUtilsTest.class.getPackageName(), "GeneratedBean");
        int generated = ClassFile.ACC_PUBLIC | ClassFile.ACC_SYNTHETIC;
        byte[] bytes = ClassFile.of().build(bean, builder -> builder
            .withFlags(ClassFile.ACC_PUBLIC | ClassFile.ACC_SUPER)
            .withField("visible", CD_int, ClassFile.ACC_PUBLIC)
            .withField("state", CD_int, generated)
            .withMethodBody("getOrphan", MethodTypeDesc.of(CD_int), generated | ClassFile.ACC_BRIDGE,
                code -> code.iconst_0().ireturn())
            .withMethodBody("getHelper", MethodTypeDesc.of(CD_int), generated, code -> code.iconst_0().ireturn()));
        var type = MethodHandles.lookup().defineHiddenClass(bytes, false).lookupClass();
        var names = PropertyUtils.getReadableProperties(type).stream().map(Property::name).toList();
        assertEquals(List.of("visible"), names);
    }

    public static class NameCollision {
        public Number getI() {
            return 0;
        }

        // Both ASCII I and dotted capital İ (U+0130) map to the property name "i".
        public Integer getİ() {
            return 1;
        }
    }

    @Test
    void distinctGetterNamesCannotWinANamingConflictByReturnType() {
        assertThrows(IllegalArgumentException.class, () -> PropertyUtils.findProperty(NameCollision.class, "i"));
    }

    public interface Described {
        default String getDescription() {
            return "default";
        }
    }

    public static class Parent<T extends Number> {
        public String id = "parent";
        public List<T> scores;

        public T getValue() {
            return null;
        }

        public T getLimit() {
            return null;
        }

        public String getTitle() {
            return "getter";
        }
    }

    public static final class Child extends Parent<Integer> implements Described {
        public long id = 42;
        public String title = "field";

        @Override
        public Integer getValue() {
            return 10;
        }
    }

    @Test
    void readsJdkPropertiesThroughPublicInterfacesAndVisibilityBridges() {
        var entry = Map.entry("key", "value");
        assertEquals(List.of("key", "value"), PropertyUtils.getReadableProperties(entry.getClass())
            .stream().map(Property::name).toList());
        var keys = ConcurrentHashMap.newKeySet();
        var map = PropertyUtils.findProperty(ConcurrentHashMap.KeySetView.class, "map").orElseThrow();
        assertSame(keys.getMap(), map.get(keys));
        assertEquals(ConcurrentHashMap.class, map.rawType());
    }

    private static class Internal {
        public final String id = "id";

        @Label("Items")
        public List<String> getItems() {
            return List.of("one");
        }
    }

    public static class Published extends Internal {
    }

    @Test
    void aVisibilityBridgePreservesTheOriginalGetterMetadata() throws NoSuchMethodException {
        var items = PropertyUtils.findProperty(Published.class, "items").orElseThrow();
        assertEquals(List.of("one"), items.get(new Published()));
        assertEquals(Internal.class.getMethod("getItems"), items.source());
        assertEquals("Items", items.source().getAnnotation(Label.class).value());
        assertEquals(new TypeReference<List<String>>() {}.getType(), items.genericType());
        assertEquals("id", PropertyUtils.findProperty(Published.class, "id").orElseThrow().get(new Published()));
    }

    @Test
    @SuppressWarnings("deprecation") // Inspect the override flag, independent of the test's own access.
    void declaredAccessIsRetainedByTheReaderOnly() {
        var properties = PropertyUtils.getReadableProperties(Internal.class, AccessPolicy.DECLARED);
        assertEquals(List.of("id", List.of("one")), properties.stream().map(p -> p.get(new Internal())).toList());
        for (var property : properties) {
            assertFalse(((AccessibleObject) property.source()).isAccessible());
        }
        assertTrue(PropertyUtils.getReadableProperties(Internal.class).isEmpty());
    }

    public interface Named {
        default String getName() {
            return "public";
        }
    }

    private record LocalName(String name) implements Named {}

    @Test
    void anInaccessibleRecordComponentDoesNotReserveTheGetterName() {
        var target = new LocalName("component");
        assertEquals("public", PropertyUtils.findProperty(LocalName.class, "name").orElseThrow().get(target));
        var declared = PropertyUtils.getReadableProperties(LocalName.class, AccessPolicy.DECLARED);
        assertEquals(1, declared.size());
        assertEquals("component", declared.getFirst().get(target));
    }

    public interface Count {
        Number getCount();
    }

    private static class HiddenCount implements Count {
        @Override
        public Integer getCount() {
            return 42;
        }
    }

    @Test
    void aPublicInterfaceCanDispatchToANarrowerHiddenOverride() {
        var target = new HiddenCount();
        var property = PropertyUtils.findProperty(HiddenCount.class, "count").orElseThrow();
        assertEquals(Integer.class, property.rawType());
        assertEquals(42, property.get(target));
        assertEquals(42, AccessorRef.method("getCount").resolve(HiddenCount.class, Integer.class).get(target));
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.method("getCount").resolve(Count.class, Integer.class));
    }

    @Test
    void selectsTheNearestFieldAndIgnoresBridgeMethods() throws ReflectiveOperationException {
        var child = new Child();
        var properties = PropertyUtils.getReadableProperties(Child.class);
        assertEquals(List.of("description", "id", "limit", "scores", "title", "value"),
            properties.stream().map(Property::name).toList());
        assertEquals(List.of("default", 42L), properties.subList(0, 2).stream().map(p -> p.get(child)).toList());
        var id = PropertyUtils.findProperty(Child.class, "id").orElseThrow();
        assertEquals(Child.class.getField("id"), id.source());
        assertEquals(long.class, id.rawType());
        assertEquals("getter", PropertyUtils.findProperty(Child.class, "title").orElseThrow().get(child));
        var value = properties.getLast();
        assertEquals(10, value.get(child));
        assertEquals(Integer.class, value.genericType());
        assertFalse(assertInstanceOf(Method.class, value.source()).isBridge());
    }

    @Test
    void reportsGenericDeclarationsWithoutResolvingInheritedTypeVariables() throws NoSuchFieldException {
        var limit = PropertyUtils.findProperty(Child.class, "limit").orElseThrow();
        assertEquals(Parent.class.getTypeParameters()[0], limit.genericType());
        assertEquals(Number.class, limit.rawType());
        var scores = PropertyUtils.findProperty(Child.class, "scores").orElseThrow();
        assertEquals(Parent.class.getField("scores").getGenericType(), scores.genericType());
        assertEquals(List.class, scores.rawType());
    }

    public interface A {
        Number getCount();
    }

    public interface B {
        Number getCount();
    }

    public interface C {
        Integer getCount();
    }

    public interface Narrow extends A, C {
    }

    public interface Ambiguous extends A, B {
        default int getSize() {
            return 2;
        }
    }

    @Test
    void prefersACovariantGetterAndReportsUnrelatedTiesOnlyForTheRequestedName() throws NoSuchMethodException {
        var narrow = PropertyUtils.findProperty(Narrow.class, "count").orElseThrow();
        assertEquals(C.class.getMethod("getCount"), narrow.source());
        assertEquals(3, narrow.get(() -> 3));
        var failure = assertThrows(IllegalArgumentException.class,
            () -> PropertyUtils.getReadableProperties(Ambiguous.class));
        assertTrue(failure.getMessage().contains("Ambiguous#count"));
        assertThrows(IllegalArgumentException.class, () -> PropertyUtils.findProperty(Ambiguous.class, "count"));
        assertEquals(2, PropertyUtils.findProperty(Ambiguous.class, "size").orElseThrow().get(() -> 3));
    }

    public static class Broken {
        public String getMessage() throws IOException {
            throw new IOException("cannot read");
        }
    }

    @Test
    void propagatesGetterFailuresAtReadTimeWithTheOriginalCause() {
        var message = PropertyUtils.getReadableProperties(Broken.class).getFirst();
        var failure = assertThrows(IllegalStateException.class, () -> message.get(new Broken()));
        assertTrue(failure.getMessage().contains("Broken#getMessage"));
        assertInstanceOf(IOException.class, failure.getCause());
    }
}

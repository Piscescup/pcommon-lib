package io.github.piscescup.pcommon.lang.annotation;

import org.junit.jupiter.api.Test;

import java.lang.annotation.Inherited;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;

import static java.lang.annotation.RetentionPolicy.RUNTIME;
import static org.junit.jupiter.api.Assertions.*;

class AnnotationUtilsTest {
    @Retention(RUNTIME)
    @interface TagInfo {
    }

    @Retention(RUNTIME)
    @interface ContainerInfo {
    }

    @Retention(RUNTIME)
    @TagInfo
    @Repeatable(Tags.class)
    @Inherited
    @interface Tag {
        String value();
    }

    @Retention(RUNTIME)
    @ContainerInfo
    @Inherited
    @interface Tags {
        Tag[] value();
    }

    @Retention(RUNTIME)
    @interface OtherTags {
        Tag[] value();
    }

    @Retention(RUNTIME)
    @interface Labels {
        TagInfo[] value();
    }

    @Retention(RUNTIME)
    @interface Named {
        String name();
    }

    @Retention(RUNTIME)
    @Tag("meta-one")
    @Tag("meta-two")
    @interface Group {
    }

    @Retention(RUNTIME)
    @Tag("near")
    @interface Marked {
    }

    @Retention(RUNTIME)
    @Marked
    @interface Nested {
    }

    @Retention(RUNTIME)
    @Other
    @interface Cycle {
    }

    @Retention(RUNTIME)
    @Cycle
    @interface Other {
    }

    @Nested
    @Tag("direct")
    @Tag("second")
    static class Sample {
        @Nested
        String field;

        @Cycle
        void run() {
        }
    }

    static class Child extends Sample {
    }

    @Test
    void doesNotTreatOrdinaryAnnotationArraysAsRepeatableContainers() {
        @Labels({@TagInfo})
        @Named(name = "example")
        class Labelled {
        }
        assertTrue(AnnotationUtils.hasAnnotation(Labelled.class, Labels.class));
        assertFalse(AnnotationUtils.hasAnnotation(Labelled.class, TagInfo.class));
    }

    @Test
    void sharedRepeatableTypesDoNotChangeTheNearestMatchOrPreventTermination() {
        @Group
        @Tag("first")
        @Tag("second")
        class Combined {
        }
        assertEquals("first", AnnotationUtils.findAnnotation(Combined.class, Tag.class).orElseThrow().value());
        assertFalse(AnnotationUtils.hasAnnotation(Combined.class, Cycle.class));
    }

    @Test
    void prefersDirectRepeatableAndInheritedAnnotations() {
        assertEquals("direct", AnnotationUtils.findAnnotation(Sample.class, Tag.class).orElseThrow().value());
        assertEquals("direct", AnnotationUtils.findAnnotation(Child.class, Tag.class).orElseThrow().value());
    }

    @Test
    void followsMetaAnnotationsAndStopsOnCycles() throws ReflectiveOperationException {
        var field = Sample.class.getDeclaredField("field");
        assertEquals("near", AnnotationUtils.findAnnotation(field, Tag.class).orElseThrow().value());
        var method = Sample.class.getDeclaredMethod("run");
        assertTrue(AnnotationUtils.hasAnnotation(method, Other.class));
        assertFalse(AnnotationUtils.hasAnnotation(method, Tag.class));
        assertThrows(NullPointerException.class, () -> AnnotationUtils.hasAnnotation(null, Tag.class));
    }

    @Test
    void searchesTheRepeatedTypeAndTheContainerOnlyForPresentAnnotations() {
        @Tag("one")
        @Tag("two")
        class Repeated {
        }
        class InheritedTags extends Repeated {
        }
        @Tags({})
        class Empty {
        }
        @OtherTags({@Tag("other")})
        class OrdinaryArray {
        }

        assertTrue(AnnotationUtils.hasAnnotation(Repeated.class, TagInfo.class));
        assertTrue(AnnotationUtils.hasAnnotation(InheritedTags.class, TagInfo.class));
        assertTrue(AnnotationUtils.hasAnnotation(Repeated.class, ContainerInfo.class));
        assertTrue(AnnotationUtils.hasAnnotation(Empty.class, ContainerInfo.class));
        assertFalse(AnnotationUtils.hasAnnotation(Empty.class, TagInfo.class));
        assertFalse(AnnotationUtils.hasAnnotation(OrdinaryArray.class, TagInfo.class));
    }
}

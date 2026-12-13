package io.github.piscescup.pcommon.lang.annotation;

import org.junit.jupiter.api.Test;

import java.lang.annotation.Inherited;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;

import static java.lang.annotation.RetentionPolicy.RUNTIME;
import static org.junit.jupiter.api.Assertions.*;

class AnnotationUtilsTest {
    @Retention(RUNTIME)
    @Repeatable(Tags.class)
    @Inherited
    @interface Tag { String value(); }

    @Retention(RUNTIME)
    @Inherited
    @interface Tags { Tag[] value(); }

    @Retention(RUNTIME)
    @Tag("near")
    @interface Marked {}

    @Retention(RUNTIME)
    @Marked
    @interface Nested {}

    @Retention(RUNTIME)
    @Other
    @interface Cycle {}

    @Retention(RUNTIME)
    @Cycle
    @interface Other {}

    @Nested
    @Tag("direct")
    @Tag("second")
    static class Sample {
        @Nested
        String field;

        @Cycle
        void run() {}
    }

    static class Child extends Sample {}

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
}

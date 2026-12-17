package io.github.piscescup.pcommon.lang.reflect;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FieldUtilsTest {
    @Test
    void ignoresTheSyntheticFieldForACapturedVariable() {
        var prefix = new StringBuilder("item");
        class Local {
            int id;

            String label() {
                return prefix.toString() + id;
            }
        }
        assertEquals("item0", new Local().label());
        assertEquals(List.of("id"), FieldUtils.getInstanceFields(Local.class).stream().map(Field::getName).toList());
    }

    static class Parent {
        private static final String LABEL = "parent";
        private int id;
        private List<String> names;
    }

    static class Child extends Parent {
        private String id;
    }

    @Test
    void findsTheNearestDeclarationAndInheritedPrivateFields() {
        assertEquals(Child.class, FieldUtils.findField(Child.class, "id").orElseThrow().getDeclaringClass());
        Field names = FieldUtils.findField(Child.class, "names").orElseThrow();
        assertEquals(new TypeReference<List<String>>() {
        }.getType(), names.getGenericType());
        assertTrue(FieldUtils.findField(Child.class, "unknown").isEmpty());
    }

    @Test
    void listsInstanceFieldsIncludingBothHiddenDeclarations() {
        var fields = FieldUtils.getInstanceFields(Child.class);
        assertEquals(3, fields.size());
        assertEquals(Child.class, fields.getFirst().getDeclaringClass());
        assertEquals(2, fields.stream().filter(field -> field.getName().equals("id")).count());
        assertTrue(fields.stream().noneMatch(field -> field.getName().equals("LABEL")));
        assertThrows(UnsupportedOperationException.class, fields::clear);
    }
}

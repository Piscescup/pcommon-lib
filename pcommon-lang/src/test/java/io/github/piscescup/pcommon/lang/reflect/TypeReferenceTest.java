package io.github.piscescup.pcommon.lang.reflect;

import org.junit.jupiter.api.Test;

import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TypeReferenceTest {
    private static class Names extends TypeReference<List<String>> {
    }

    @Test
    void capturesOrdinaryClassesAndPrimitiveArrays() {
        var reference = new TypeReference<String>() {
        };
        assertSame(String.class, reference.getType());
        assertSame(String.class, reference.getRawType());
        assertSame(int[][].class, new TypeReference<int[][]>() {
        }.getRawType());
    }

    @Test
    void preservesNestedArgumentsAndWildcards() {
        var reference = new TypeReference<Map<String, List<? extends Number>>>() {
        };
        assertSame(Map.class, reference.getRawType());
        var captured = assertInstanceOf(ParameterizedType.class, reference.getType());
        Type[] arguments = captured.getActualTypeArguments();
        assertSame(String.class, arguments[0]);
        assertEquals(new TypeReference<List<? extends Number>>() {
        }.getType(), arguments[1]);
        assertEquals("java.util.Map<java.lang.String, java.util.List<? extends java.lang.Number>>",
            reference.toString());
    }

    @Test
    void erasesOnlyTheArgumentsOfAGenericArray() {
        var reference = new TypeReference<List<? super Integer>[][]>() {
        };
        assertInstanceOf(GenericArrayType.class, reference.getType());
        assertSame(List[][].class, reference.getRawType());
        assertNotEquals(new TypeReference<List<Integer>[][]>() {
        }, reference);
    }

    @Test
    void comparesCapturedTypesAcrossNamedAndAnonymousSubclasses() {
        var anonymous = new TypeReference<List<String>>() {
        };
        var named = new Names() {
        };
        assertEquals(anonymous, named);
        assertEquals(named.hashCode(), anonymous.hashCode());
        assertNotEquals(new TypeReference<List<Long>>() {
        }, named);
        assertNotEquals(named, named.getType());
    }

    @Test
    @SuppressWarnings("rawtypes")
    void rejectsRawReferences() {
        assertThrows(IllegalStateException.class, () -> new TypeReference() {
        });
    }

    @Test
    void refusesToGuessAnErasedTypeArgument() {
        assertThrows(IllegalStateException.class, TypeReferenceTest::<String>unresolvedReference);
        assertThrows(IllegalStateException.class, TypeReferenceTest::<Integer>unresolvedArray);
    }

    private static <T> TypeReference<T> unresolvedReference() {
        return new TypeReference<T>() {
        };
    }

    private static <T> TypeReference<List<? super T>[]> unresolvedArray() {
        return new TypeReference<List<? super T>[]>() {
        };
    }
}

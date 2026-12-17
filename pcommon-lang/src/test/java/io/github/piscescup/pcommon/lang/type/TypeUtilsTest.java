package io.github.piscescup.pcommon.lang.type;

import io.github.piscescup.pcommon.lang.reflect.TypeReference;
import org.junit.jupiter.api.Test;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TypeUtilsTest {
    static class Parent<T> {
        class Child {
        }
    }

    static class Sample<T extends Number & Comparable<T>> {
        T[][] matrix;
        Map<String, List<? super T>[]> unresolved;
        List<? extends T> upper;
        Parent<T>.Child nested;
    }

    @Test
    void distinguishesAnErasedUpperBoundFromAResolvedType() throws NoSuchFieldException {
        Type array = Sample.class.getDeclaredField("matrix").getGenericType();
        assertFalse(TypeUtils.isResolved(array));
        assertSame(Number[][].class, TypeUtils.getRawType(array));
        assertFalse(TypeUtils.isResolved(Sample.class.getDeclaredField("unresolved").getGenericType()));
        assertFalse(TypeUtils.isResolved(Sample.class.getDeclaredField("upper").getGenericType()));
        assertFalse(TypeUtils.isResolved(Sample.class.getDeclaredField("nested").getGenericType()));
        assertTrue(TypeUtils.isResolved(new TypeReference<List<? extends Number>[]>() {
        }.getType()));
    }

    @Test
    void rejectsUnknownTypeImplementationsInsteadOfGuessingTheErasure() {
        Type unknown = new Type() {
        };
        assertThrows(IllegalArgumentException.class, () -> TypeUtils.isResolved(unknown));
        assertThrows(IllegalArgumentException.class, () -> TypeUtils.getRawType(unknown));
    }

    @Test
    void extractsTheUpperBoundOfEachWildcard() {
        var ref = new TypeReference<Map<? extends CharSequence, ? super Integer>>() {
        };
        var types = ((ParameterizedType) ref.getType()).getActualTypeArguments();
        assertSame(CharSequence.class, TypeUtils.getRawType(types[0]));
        assertSame(Object.class, TypeUtils.getRawType(types[1]));
        assertSame(int[].class, TypeUtils.getRawType(int[].class));
        assertThrows(NullPointerException.class, () -> TypeUtils.getRawType(null));
    }
}

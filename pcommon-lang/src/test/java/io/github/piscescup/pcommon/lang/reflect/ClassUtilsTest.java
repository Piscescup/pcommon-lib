package io.github.piscescup.pcommon.lang.reflect;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClassUtilsTest {
    @Test
    void boxesAllPrimitiveTokensAndPreservesReferenceTypes() {
        Class<Integer> boxedInt = ClassUtils.boxed(int.class);
        assertSame(Integer.class, boxedInt);
        assertSame(Boolean.class, ClassUtils.boxed(boolean.class));
        assertSame(Byte.class, ClassUtils.boxed(byte.class));
        assertSame(Character.class, ClassUtils.boxed(char.class));
        assertSame(Short.class, ClassUtils.boxed(short.class));
        assertSame(Long.class, ClassUtils.boxed(long.class));
        assertSame(Float.class, ClassUtils.boxed(float.class));
        assertSame(Double.class, ClassUtils.boxed(double.class));
        assertSame(Void.class, ClassUtils.boxed(void.class));
        assertSame(Integer.class, ClassUtils.boxed(Integer.class));
        assertSame(int[].class, ClassUtils.boxed(int[].class));
        assertThrows(NullPointerException.class, () -> ClassUtils.boxed(null));
    }

    @Test
    void resolvesTheRuntimeSubtypeAndArrayComponent() {
        Number value = 1;
        Class<? extends Number> type = ClassUtils.getClass(value);
        assertSame(Integer.class, type);

        Number[] values = new Integer[]{1};
        Class<? extends Number[]> arrayType = ClassUtils.getClass(values);
        Class<? extends Number> componentType = ClassUtils.getComponentType(arrayType);
        assertSame(Integer.class, componentType);
        assertSame(String[].class, ClassUtils.getComponentType(String[][].class));
        assertNull(ClassUtils.getClass(null));
        assertNull(ClassUtils.getComponentType(null));
    }
}

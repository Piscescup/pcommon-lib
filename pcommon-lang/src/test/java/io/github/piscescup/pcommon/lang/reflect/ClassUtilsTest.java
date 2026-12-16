package io.github.piscescup.pcommon.lang.reflect;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClassUtilsTest {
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

package io.github.piscescup.pcommon.lang.reflect;

import io.github.piscescup.pcommon.lang.validation.ArgumentValidation;
import io.github.piscescup.pcommon.lang.validation.StateValidation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.*;

class UtilityConstructorTest {
    @ParameterizedTest
    @ValueSource(classes = {MethodUtils.class, ArgumentValidation.class, StateValidation.class})
    void guardedConstructorsRejectEvenReflectiveInstantiation(Class<?> utility) throws NoSuchMethodException {
        var constructor = utility.getDeclaredConstructor();
        assertTrue(Modifier.isPrivate(constructor.getModifiers()));
        assertTrue(constructor.trySetAccessible());
        var failure = assertThrows(InvocationTargetException.class, constructor::newInstance);
        var cause = assertInstanceOf(UnsupportedOperationException.class, failure.getCause());
        assertTrue(cause.getMessage().contains(utility.getCanonicalName()));
    }
}

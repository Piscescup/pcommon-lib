package io.github.piscescup.pcommon.lang.reflect;

import org.junit.jupiter.api.Test;

import java.lang.classfile.ClassFile;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.lang.invoke.MethodHandles;

import static java.lang.constant.ConstantDescs.CD_double;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MethodUtilsTest {
    abstract static class Methods {
        public static final void factory() {
        }

        private static final void helper() {
        }

        public static void start() {
        }

        private static void stop() {
        }

        protected abstract void action();

        synchronized void update() {
        }

        public native void read();

        private void reset() {
        }
    }

    @Test
    void recognizesStrictFloatingPointMethodsInPreJava17ClassFiles() throws ReflectiveOperationException {
        // Current javac no longer emits ACC_STRICT. Read a Java 16 method in the same VM.
        var name = ClassDesc.of(getClass().getPackageName(), "LegacyFloatingPoint");
        var bytes = ClassFile.of().build(name, builder -> builder.withVersion(ClassFile.JAVA_16_VERSION, 0)
            .withMethodBody("zero", MethodTypeDesc.of(CD_double), ClassFile.ACC_STATIC | ClassFile.ACC_STRICT,
                code -> code.dconst_0().dreturn()));
        var legacy = MethodHandles.lookup().defineHiddenClass(bytes, false).lookupClass();
        var zero = legacy.getDeclaredMethod("zero");
        assertTrue(MethodUtils.isStrict(zero));
        assertTrue(MethodUtils.isStatic(zero));
        assertTrue(MethodUtils.isPackagePrivate(zero));
    }

    @Test
    void staticChecksDoNotImplyFinalOrTheOppositeVisibility() throws NoSuchMethodException {
        var start = Methods.class.getDeclaredMethod("start");
        var stop = Methods.class.getDeclaredMethod("stop");
        assertTrue(MethodUtils.isPublicStatic(start));
        assertTrue(MethodUtils.isPrivateStatic(stop));
        assertFalse(MethodUtils.isPublicStatic(stop));
        assertFalse(MethodUtils.isPrivateStatic(start));
        assertFalse(MethodUtils.isPublicStaticFinal(start));
        assertFalse(MethodUtils.isPrivateStaticFinal(stop));
        assertFalse(MethodUtils.isPublicStaticFinal(Methods.class.getDeclaredMethod("read")));
        assertFalse(MethodUtils.isPrivateStaticFinal(Methods.class.getDeclaredMethod("reset")));
    }

    @Test
    void ordinaryInstanceMethodHasNoAdditionalModifiers() throws NoSuchMethodException {
        var method = Methods.class.getDeclaredMethod("reset");
        assertFalse(MethodUtils.isStatic(method));
        assertFalse(MethodUtils.isPublic(method));
        assertFalse(MethodUtils.isProtected(method));
        assertFalse(MethodUtils.isFinal(method));
        assertFalse(MethodUtils.isSynchronized(method));
        assertFalse(MethodUtils.isNative(method));
        assertFalse(MethodUtils.isStrict(method));
        assertFalse(MethodUtils.isPrivate(Methods.class.getDeclaredMethod("read")));
    }

    @Test
    void combinedModifiersRequireEveryFlag() throws NoSuchMethodException {
        var factory = Methods.class.getDeclaredMethod("factory");
        var helper = Methods.class.getDeclaredMethod("helper");
        var reset = Methods.class.getDeclaredMethod("reset");
        var read = Methods.class.getDeclaredMethod("read");

        assertTrue(MethodUtils.isPublicStaticFinal(factory));
        assertTrue(MethodUtils.isPublicStatic(factory));
        assertTrue(MethodUtils.isFinal(factory));
        assertTrue(MethodUtils.isStatic(factory));
        assertFalse(MethodUtils.isPrivateStaticFinal(factory));
        assertTrue(MethodUtils.isPrivateStaticFinal(helper));
        assertTrue(MethodUtils.isPrivateStatic(helper));
        assertFalse(MethodUtils.isPublicStaticFinal(helper));
        assertTrue(MethodUtils.isPrivate(reset));
        assertFalse(MethodUtils.isPrivateStatic(reset));
        assertTrue(MethodUtils.isPublic(read));
        assertTrue(MethodUtils.isNative(read));
        assertFalse(MethodUtils.isPublicStatic(read));
    }

    @Test
    void distinguishesPackageAccessFromProtectedAndAbstractMethods() throws NoSuchMethodException {
        var update = Methods.class.getDeclaredMethod("update");
        var action = Methods.class.getDeclaredMethod("action");
        assertTrue(MethodUtils.isPackagePrivate(update));
        assertTrue(MethodUtils.isSynchronized(update));
        assertFalse(MethodUtils.isAbstract(update));
        assertTrue(MethodUtils.isAbstract(action));
        assertTrue(MethodUtils.isProtected(action));
        assertFalse(MethodUtils.isPackagePrivate(action));
        assertFalse(MethodUtils.isPackagePrivate(Methods.class.getDeclaredMethod("factory")));
        assertFalse(MethodUtils.isPackagePrivate(Methods.class.getDeclaredMethod("reset")));
    }

    @Test
    void missingMethodsHaveNoModifiers() {
        assertFalse(MethodUtils.isPublic(null));
        assertFalse(MethodUtils.isProtected(null));
        assertFalse(MethodUtils.isPrivate(null));
        assertFalse(MethodUtils.isPackagePrivate(null));
        assertFalse(MethodUtils.isStatic(null));
        assertFalse(MethodUtils.isFinal(null));
        assertFalse(MethodUtils.isAbstract(null));
        assertFalse(MethodUtils.isSynchronized(null));
        assertFalse(MethodUtils.isNative(null));
        assertFalse(MethodUtils.isStrict(null));
        assertFalse(MethodUtils.isPublicStatic(null));
        assertFalse(MethodUtils.isPrivateStatic(null));
        assertFalse(MethodUtils.isPublicStaticFinal(null));
        assertFalse(MethodUtils.isPrivateStaticFinal(null));
    }
}

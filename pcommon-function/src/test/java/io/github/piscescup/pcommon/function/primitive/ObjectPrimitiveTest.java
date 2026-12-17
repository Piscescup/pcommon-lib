package io.github.piscescup.pcommon.function.primitive;

import io.github.piscescup.pcommon.function.ObjIntConsumer;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Stream;

import static io.github.piscescup.pcommon.function.primitive.PrimitiveFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Contracts shared by callbacks taking an object followed by one primitive value.
 */
class ObjectPrimitiveTest {
    private record Api(Primitive primitive, Class<?> type, Method method, String partialName, Object result) {
        Object call(Object target, Object key, Object value) throws ReflectiveOperationException {
            return method.invoke(target, key, value);
        }

        Object call(Object target) throws ReflectiveOperationException {
            return call(target, "key", primitive.inputs().getFirst());
        }

        void assertInputs(Object[] arguments) {
            assertArrayEquals(new Object[]{"key", primitive.inputs().getFirst()}, arguments);
        }

        @Override
        public String toString() {
            return type.getSimpleName();
        }
    }

    private static Api api(Primitive p, String suffix, String method, String partialName, Object result)
        throws ReflectiveOperationException {
        var type = Class.forName(ObjIntConsumer.class.getPackageName() + ".Obj" + p.prefix() + suffix);
        return new Api(p, type, type.getMethod(method, Object.class, p.type()), partialName, result);
    }

    static Stream<Api> consumers() throws ReflectiveOperationException {
        var cases = Stream.<Api>builder();
        for (var p : PRIMITIVES) cases.add(api(p, "Consumer", "accept", "accept", null));
        return cases.build();
    }

    static Stream<Api> predicates() throws ReflectiveOperationException {
        var cases = Stream.<Api>builder();
        for (var p : PRIMITIVES) cases.add(api(p, "Predicate", "test", "test", false));
        return cases.build();
    }

    static Stream<Api> objectFunctions() throws ReflectiveOperationException {
        var cases = Stream.<Api>builder();
        for (var p : PRIMITIVES) cases.add(api(p, "ToObjFunction", "apply", "apply", "result"));
        return cases.build();
    }

    static Stream<Api> primitiveFunctions() throws ReflectiveOperationException {
        var cases = Stream.<Api>builder();
        for (var p : PRIMITIVES) {
            cases.add(api(p, "To" + p.prefix() + "Function", "applyAs" + p.prefix(), "apply", p.changed()));
        }
        return cases.build();
    }

    @ParameterizedTest
    @MethodSource({"consumers", "predicates", "objectFunctions", "primitiveFunctions"})
    void partialAndCurriedCallbacksDeferWorkAndKeepTheBoundObject(Api api) throws ReflectiveOperationException {
        var type = api.type();
        var bound = new Object();
        var received = new ArrayList<Object>();
        var original = callback(type, args -> {
            assertSame(bound, args[0]);
            received.add(args[1]);
            return api.result();
        });
        var narrow = type.getMethod("narrow", type);
        assertSame(original, narrow.invoke(null, original));
        var partial = type.getMethod(api.partialName(), Object.class);
        var unary = partial.getReturnType().getMethod(api.method().getName(), api.primitive().type());
        var error = assertThrows(InvocationTargetException.class, () -> partial.invoke(original, (Object) null));
        assertInstanceOf(NullPointerException.class, error.getCause());
        var direct = partial.invoke(original, bound);
        @SuppressWarnings("unchecked")
        var curry = (Function<Object, ?>) type.getMethod("curried").invoke(original);
        var curried = curry.apply(bound);
        assertTrue(received.isEmpty());
        var first = api.primitive().inputs().getFirst();
        var second = api.primitive().changed();
        assertEquals(api.result(), unary.invoke(direct, first));
        assertEquals(api.result(), unary.invoke(curried, second));
        assertEquals(List.of(first, second), received);
    }

    @ParameterizedTest
    @MethodSource({"predicates", "objectFunctions", "primitiveFunctions"})
    void memoizationRetriesFailuresAndKeysOnBothInputs(Api api) throws ReflectiveOperationException {
        var type = api.type();
        record Arguments(Object key, Object value) {
        }
        var attempts = new ArrayList<Arguments>();
        var failure = new IllegalStateException("retry");
        var original = callback(type, args -> {
            attempts.add(new Arguments(args[0], args[1]));
            if (attempts.size() == 1) throw failure;
            return api.result();
        });
        var memoize = type.getMethod("memorized");
        var isMemoized = type.getMethod("isMemorized");
        assertEquals(false, isMemoized.invoke(original));
        var cached = memoize.invoke(original);
        assertEquals(true, isMemoized.invoke(cached));
        assertSame(cached, memoize.invoke(cached));
        assertSame(failure, assertThrows(InvocationTargetException.class, () -> api.call(cached)).getCause());
        var first = api.primitive().inputs().getFirst();
        var second = api.primitive().changed();
        assertEquals(api.result(), api.call(cached));
        assertEquals(api.result(), api.call(cached, new String("key"), first));
        assertEquals(2, attempts.size());
        assertEquals(api.result(), api.call(cached, "other", first));
        assertEquals(api.result(), api.call(cached, "key", second));
        assertEquals(api.result(), api.call(cached, "key", second));
        assertEquals(List.of(new Arguments("key", first), new Arguments("key", first),
            new Arguments("other", first), new Arguments("key", second)), attempts);
    }

    @ParameterizedTest
    @MethodSource("objectFunctions")
    void nullResultsCanBeRecomputedAndSuccessfulResultsAreReused(Api api) throws ReflectiveOperationException {
        var calls = new AtomicInteger();
        var original = callback(api.type(), args -> calls.getAndIncrement() == 0 ? null : api.result());
        var cached = api.type().getMethod("memorized").invoke(original);
        assertNull(api.call(cached));
        assertSame(api.result(), api.call(cached));
        assertSame(api.result(), api.call(cached));
        assertEquals(2, calls.get());
    }

    @ParameterizedTest
    @MethodSource("consumers")
    void chainingPreservesOrderAndStopsOnFailure(Api api) throws ReflectiveOperationException {
        var type = api.type();
        var calls = new ArrayList<String>();
        var before = callback(type, args -> {
            api.assertInputs(args);
            return calls.add("before");
        });
        var after = callback(type, args -> {
            api.assertInputs(args);
            return calls.add("after");
        });
        assertSame(before, type.getMethod("of", type).invoke(null, before));
        var chain = type.getMethod("andThen", type);
        var empty = type.getMethod("empty").invoke(null);
        api.call(chain.invoke(chain.invoke(before, empty), after));
        assertEquals(List.of("before", "after"), calls);
        calls.clear();
        var failure = new IllegalArgumentException();
        var broken = callback(type, args -> {
            throw failure;
        });
        var combined = chain.invoke(broken, after);
        assertSame(failure, assertThrows(InvocationTargetException.class, () -> api.call(combined)).getCause());
        assertTrue(calls.isEmpty());
    }

    @ParameterizedTest
    @MethodSource("predicates")
    void logicalOperatorsShortCircuitAndMatchTheTruthTable(Api api) throws ReflectiveOperationException {
        var type = api.type();
        var yes = type.getMethod("always").invoke(null);
        var no = type.getMethod("never").invoke(null);
        var unexpected = callback(type, args -> fail("unexpected evaluation"));
        var matches = callback(type, args -> {
            api.assertInputs(args);
            return true;
        });
        var and = type.getMethod("and", type);
        var or = type.getMethod("or", type);
        var negate = type.getMethod("negate");
        assertEquals(false, api.call(and.invoke(no, unexpected)));
        assertEquals(true, api.call(or.invoke(yes, unexpected)));
        assertEquals(true, api.call(and.invoke(yes, matches)));
        assertEquals(false, api.call(and.invoke(yes, no)));
        assertEquals(true, api.call(or.invoke(no, matches)));
        assertEquals(false, api.call(or.invoke(no, no)));
        assertEquals(false, api.call(negate.invoke(yes)));
        assertEquals(true, api.call(negate.invoke(no)));
    }

    @ParameterizedTest
    @MethodSource("objectFunctions")
    void objectResultsCanChangeTypeAfterComposition(Api api) throws ReflectiveOperationException {
        var type = api.type();
        var constant = type.getMethod("constant", Object.class);
        var error = assertThrows(InvocationTargetException.class, () -> constant.invoke(null, (Object) null));
        assertInstanceOf(NullPointerException.class, error.getCause());
        var original = constant.invoke(null, "value");
        assertSame(original, type.getMethod("of", type).invoke(null, original));
        Function<String, Integer> length = String::length;
        var composed = type.getMethod("andThen", Function.class).invoke(original, length);
        assertEquals(5, api.call(composed));
    }

    @ParameterizedTest
    @MethodSource("primitiveFunctions")
    void boxedApplyAndCompositionUseThePrimitiveResult(Api api) throws ReflectiveOperationException {
        var type = api.type();
        var primitive = api.primitive();
        var original = type.getMethod("constant", primitive.type()).invoke(null, api.result());
        assertSame(original, type.getMethod("of", type).invoke(null, original));
        var boxed = type.getMethod("boxedApply", Object.class, primitive.type());
        var first = primitive.inputs().getFirst();
        assertEquals(api.result(), boxed.invoke(original, "key", first));
        var error = assertThrows(InvocationTargetException.class, () -> boxed.invoke(original, null, first));
        assertInstanceOf(NullPointerException.class, error.getCause());
        var operator = type.getMethod("apply", Object.class).getReturnType();
        var after = callback(operator, args -> {
            assertEquals(api.result(), args[0]);
            return first;
        });
        var composed = type.getMethod("andThen", operator).invoke(original, after);
        assertEquals(first, api.call(composed));
    }
}

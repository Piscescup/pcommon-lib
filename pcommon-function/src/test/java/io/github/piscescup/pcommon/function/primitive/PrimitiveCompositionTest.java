package io.github.piscescup.pcommon.function.primitive;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static io.github.piscescup.pcommon.function.primitive.PrimitiveFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Exercises the same public composition contract across the primitive specializations.
 */
class PrimitiveCompositionTest {
    private static final String PACKAGE = PrimitiveCompositionTest.class.getPackageName() + ".";

    private record Callback(Class<?> type, Method method, Object[] input, Primitive primitive) {
        Object invoke(Object target) throws ReflectiveOperationException {
            return method.invoke(target, input);
        }

        @Override
        public String toString() {
            return type.getSimpleName();
        }
    }

    static Stream<Callback> functions() throws ReflectiveOperationException {
        return callbacks("Function", "apply");
    }

    static Stream<Callback> predicates() throws ReflectiveOperationException {
        return callbacks("Predicate", "test");
    }

    static Stream<Callback> consumers() throws ReflectiveOperationException {
        return callbacks("Consumer", "accept");
    }

    private static Stream<Callback> callbacks(String suffix, String method) throws ReflectiveOperationException {
        var cases = Stream.<Callback>builder();
        for (var primitive : PRIMITIVES) {
            // The library supplies only a subset of unary interfaces for int, long and double.
            boolean hasUnary = switch (primitive.prefix()) {
                case "Int" -> false;
                case "Long" -> !suffix.equals("Predicate");
                case "Double" -> suffix.equals("Function");
                default -> true;
            };
            for (int i = hasUnary ? 0 : 1; i < ARITIES.size(); i++) {
                var type = Class.forName(PACKAGE + primitive.prefix() + ARITIES.get(i) + suffix);
                var parameters = new Class<?>[i + 1];
                Arrays.fill(parameters, primitive.type());
                var input = primitive.inputs().subList(0, parameters.length).toArray();
                cases.add(new Callback(type, type.getMethod(method, parameters), input, primitive));
            }
        }
        return cases.build();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource({"functions", "consumers", "predicates"})
    void eachCompositionChangesOnlyItsOwnArgument(Callback api) throws ReflectiveOperationException {
        var type = api.type();
        var operator = Class.forName(PACKAGE + api.primitive().prefix() + "UnaryOperator");
        var input = api.input();
        var received = new ArrayList<Object[]>();
        Object result = switch (api.method().getName()) {
            case "apply" -> new Object();
            case "test" -> true;
            default -> null;
        };
        var original = callback(type, args -> {
            received.add(args);
            return result;
        });
        for (int index = 0; index < input.length; index++) {
            var compose = type.getMethod(input.length == 1 ? "compose" : "composeX" + (index + 1), operator);
            var failure = assertThrows(InvocationTargetException.class, () -> compose.invoke(original, (Object) null));
            assertInstanceOf(NullPointerException.class, failure.getCause());
            var transformed = new ArrayList<Object>();
            var before = callback(operator, args -> {
                transformed.add(args[0]);
                return api.primitive().changed();
            });
            var composed = compose.invoke(original, before);
            assertTrue(transformed.isEmpty());
            assertEquals(result, api.invoke(composed));
            var expected = input.clone();
            expected[index] = api.primitive().changed();
            assertEquals(List.of(input[index]), transformed, compose.getName());
            assertEquals(1, received.size());
            assertArrayEquals(expected, received.removeFirst(), compose.getName());
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("predicates")
    void predicatesShortCircuitOnlyWhenTheResultIsKnown(Callback api) throws ReflectiveOperationException {
        var type = api.type();
        var and = type.getMethod("and", type);
        var or = type.getMethod("or", type);
        var negate = type.getMethod("negate");
        var yes = callback(type, args -> {
            assertArrayEquals(api.input(), args);
            return true;
        });
        var no = callback(type, args -> {
            assertArrayEquals(api.input(), args);
            return false;
        });
        var unexpected = callback(type, _ -> fail("Expected short circuit"));
        assertEquals(false, api.invoke(and.invoke(no, unexpected)));
        assertEquals(true, api.invoke(or.invoke(yes, unexpected)));
        assertEquals(false, api.invoke(and.invoke(yes, no)));
        assertEquals(true, api.invoke(and.invoke(yes, yes)));
        assertEquals(true, api.invoke(or.invoke(no, yes)));
        assertEquals(false, api.invoke(or.invoke(no, no)));
        assertEquals(false, api.invoke(negate.invoke(yes)));
        assertEquals(true, api.invoke(negate.invoke(no)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("consumers")
    void consumersRunInOrderAndStopOnFailure(Callback api) throws ReflectiveOperationException {
        var type = api.type();
        var andThen = type.getMethod("andThen", type);
        var calls = new ArrayList<String>();
        var first = callback(type, args -> {
            assertArrayEquals(api.input(), args);
            return calls.add("first");
        });
        var second = callback(type, args -> {
            assertArrayEquals(api.input(), args);
            return calls.add("second");
        });
        api.invoke(andThen.invoke(first, second));
        assertEquals(List.of("first", "second"), calls);
        calls.clear();
        var error = new IllegalStateException("stop");
        var broken = callback(type, _ -> {
            throw error;
        });
        var chain = andThen.invoke(broken, second);
        assertSame(error, assertThrows(InvocationTargetException.class, () -> api.invoke(chain)).getCause());
        assertTrue(calls.isEmpty());
    }

    @Test
    void constantBooleanSuppliersReturnStableValues() {
        var yes = BooleanSupplier.always();
        var no = BooleanSupplier.never();
        assertTrue(yes.getAsBoolean());
        assertFalse(no.getAsBoolean());
        assertTrue(yes.getAsBoolean());
        assertFalse(no.getAsBoolean());
    }

    static Stream<Callback> boxedFunctions() throws ReflectiveOperationException {
        var cases = Stream.<Callback>builder();
        for (var primitive : PRIMITIVES) {
            if (primitive.type() == boolean.class) continue;
            boolean hasUnary = switch (primitive.prefix()) {
                case "Int", "Long", "Double" -> false;
                default -> true;
            };
            for (int i = hasUnary ? 0 : 1; i < ARITIES.size(); i++) {
                var type = Class.forName(PACKAGE + "To" + primitive.prefix() + ARITIES.get(i) + "Function");
                var parameters = new Class<?>[i + 1];
                Arrays.fill(parameters, Object.class);
                var input = new Object[i + 1];
                Arrays.setAll(input, index -> "argument " + index);
                cases.add(new Callback(type, type.getMethod("boxedApply", parameters), input, primitive));
            }
        }
        return cases.build();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("boxedFunctions")
    void boxedApplyChecksEveryArgumentBeforeDelegatingOnce(Callback api) throws ReflectiveOperationException {
        var received = new ArrayList<Object[]>();
        var function = callback(api.type(), args -> {
            received.add(args);
            return api.primitive().changed();
        });
        for (int index = 0; index < api.input().length; index++) {
            var invalid = api.input().clone();
            invalid[index] = null;
            var error = assertThrows(InvocationTargetException.class, () -> api.method().invoke(function, invalid));
            assertInstanceOf(NullPointerException.class, error.getCause(), "argument " + index);
        }
        assertTrue(received.isEmpty());
        assertEquals(api.primitive().changed(), api.invoke(function));
        assertEquals(1, received.size());
        assertArrayEquals(api.input(), received.getFirst());
    }
}

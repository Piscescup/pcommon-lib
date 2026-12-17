package io.github.piscescup.pcommon.function.primitive;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.function.Function;

final class PrimitiveFixtures {
    private PrimitiveFixtures() {
    }

    static final List<String> ARITIES = List.of("", "Bin", "Tri", "Quad", "Quin");

    record Primitive(String prefix, Class<?> type, Object changed, List<?> inputs) {
        @Override
        public String toString() {
            return prefix;
        }
    }

    static final List<Primitive> PRIMITIVES = List.of(
        new Primitive("Boolean", boolean.class, true, List.of(false, false, false, false, false)),
        new Primitive("Byte", byte.class, (byte) -1, List.of((byte) 1, (byte) 2, (byte) 3, (byte) 4, (byte) 5)),
        new Primitive("Short", short.class, (short) -1, List.of((short) 1, (short) 2, (short) 3, (short) 4, (short) 5)),
        new Primitive("Char", char.class, '水', List.of('a', 'b', 'c', 'd', 'e')),
        new Primitive("Int", int.class, Integer.MIN_VALUE, List.of(1, 2, 3, 4, 5)),
        new Primitive("Long", long.class, Long.MAX_VALUE, List.of(1L, 2L, 3L, 4L, 5L)),
        new Primitive("Float", float.class, -0f, List.of(0f, 1f, 2f, 3f, 4f)),
        new Primitive("Double", double.class, Double.NaN, List.of(0d, 1d, 2d, 3d, 4d))
    );

    // Only the abstract callback is simulated. Run each default method on the actual interface.
    static Object callback(Class<?> type, Function<Object[], Object> action) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
            (proxy, method, args) -> method.isDefault()
                ? InvocationHandler.invokeDefault(proxy, method, args)
                : action.apply(args));
    }
}

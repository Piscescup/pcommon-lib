/**
 * Defines multi-arity (arities 1–5), mixed object-primitive, primitive-specialized,
 * memoized, and exception-aware functional interfaces.
 *
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.function {
    requires transitive io.github.piscescup.pcommon.lang;
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.function;
    exports io.github.piscescup.pcommon.function.failable;
    exports io.github.piscescup.pcommon.function.primitive;
}

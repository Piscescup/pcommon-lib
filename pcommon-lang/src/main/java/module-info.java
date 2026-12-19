/**
 * Defines core Java building blocks for the {@code pcommon} library, including
 * immutable ranges, pairs and fixed-arity tuple entries, comparators,
 * reflection and property accessors, meta-annotation lookup, enum/number/exception/OS
 * utilities, and fail-fast validation.
 *
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.lang {
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.lang.annotation;
    exports io.github.piscescup.pcommon.lang.compare;
    exports io.github.piscescup.pcommon.lang.entry;
    exports io.github.piscescup.pcommon.lang.enums;
    exports io.github.piscescup.pcommon.lang.exception;
    exports io.github.piscescup.pcommon.lang.number;
    exports io.github.piscescup.pcommon.lang.pair;
    exports io.github.piscescup.pcommon.lang.range;
    exports io.github.piscescup.pcommon.lang.reflect;
    exports io.github.piscescup.pcommon.lang.system;
    exports io.github.piscescup.pcommon.lang.type;
    exports io.github.piscescup.pcommon.lang.validation;
}

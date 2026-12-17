package io.github.piscescup.pcommon.contract;

import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class BuilderTest {
    @Test
    void aFailedZipDoesNotRunLaterStagesOrPoisonTheNextBuild() {
        var failure = IllegalBuilderConfigurationException.missing("port");
        var attempts = new AtomicInteger();
        IntBuilder first = () -> {
            if (attempts.getAndIncrement() == 0) throw failure;
            return Integer.MAX_VALUE;
        };
        LongBuilder second = () -> {
            assertTrue(attempts.get() > 1, "second builder ran after a failure");
            return Long.MIN_VALUE;
        };
        var result = first.boxed().zip(second.boxed(), Math::addExact);
        assertEquals(0, attempts.get());
        assertSame(failure, assertThrows(IllegalBuilderConfigurationException.class, result::build));
        assertEquals(Long.MIN_VALUE + Integer.MAX_VALUE, result.build());
        assertEquals(2, attempts.get());
    }

    @Test
    void boxingPreservesSignedZeroAndTheOriginalNaNPayload() {
        for (long bits : new long[]{Long.MIN_VALUE, 0L, 0x7ff8000000000001L, 0xfff8000000000042L}) {
            DoubleBuilder builder = () -> Double.longBitsToDouble(bits);
            assertEquals(bits, builder.boxed().map(Double::doubleToRawLongBits).build());
        }
    }

    @Test
    void configurationErrorsPreserveTheMessageAndOriginalCause() {
        var cause = new NumberFormatException("bad port");
        var empty = new IllegalBuilderConfigurationException();
        assertNull(empty.getMessage());
        assertNull(empty.getCause());
        var wrapped = new IllegalBuilderConfigurationException(cause);
        assertSame(cause, wrapped.getCause());
        assertEquals(cause.toString(), wrapped.getMessage());
        var detailed = new IllegalBuilderConfigurationException("invalid port", cause);
        assertEquals("invalid port", detailed.getMessage());
        assertSame(cause, detailed.getCause());
        assertEquals("Missing required builder configuration: host",
            IllegalBuilderConfigurationException.missing("host").getMessage());
    }

    @Test
    void composesBoxedPrimitiveBuilders() {
        IntBuilder first = () -> 2;
        LongBuilder second = () -> 3L;
        DoubleBuilder third = () -> 1.5;
        Builder<Double> result = first.boxed().zip(second.boxed(), Long::sum)
            .zip(third.boxed(), (sum, factor) -> sum * factor);
        assertEquals("7.5", result.map(Object::toString).build());
    }

    @Test
    void checksArgumentsEagerlyAndPropagatesBuildFailures() {
        var failure = IllegalBuilderConfigurationException.missing("name");
        Builder<String> source = () -> {
            throw failure;
        };
        assertThrows(NullPointerException.class, () -> source.map(null));
        assertThrows(NullPointerException.class, () -> source.zip(source, null));
        var mapped = source.map(String::length);
        assertSame(failure, assertThrows(IllegalBuilderConfigurationException.class, mapped::build));
    }
}

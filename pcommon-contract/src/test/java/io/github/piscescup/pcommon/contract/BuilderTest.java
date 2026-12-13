package io.github.piscescup.pcommon.contract;

import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BuilderTest {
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
        Builder<String> source = () -> { throw failure; };
        assertThrows(NullPointerException.class, () -> source.map(null));
        assertThrows(NullPointerException.class, () -> source.zip(source, null));
        var mapped = source.map(String::length);
        assertSame(failure, assertThrows(IllegalBuilderConfigurationException.class, mapped::build));
    }
}

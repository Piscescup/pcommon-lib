package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.function.failable.FailableFunction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class NarrowTest {
    @Test
    void acceptsNarrowerInputsAndWiderResults() {
        BinFunction<Number, Number, Integer> sum = (a, b) -> a.intValue() + b.intValue();
        BinFunction<Integer, Integer, Number> narrowed = BinFunction.narrow(sum);
        assertSame(sum, narrowed);
        assertEquals(3, narrowed.apply(1, 2));

        TriFunction<Number, Number, Number, Integer> first = (a, b, c) -> a.intValue();
        TriFunction<Integer, Integer, Integer, Number> narrowedFirst = TriFunction.narrow(first);
        assertEquals(1, narrowedFirst.apply(1, 2, 3));
    }

    @Test
    void allowsWiderExceptionTypesAndPreservesTheOriginalException() {
        IOException failure = new IOException();
        FailableFunction<Number, Integer, IOException> source = n -> {
            throw failure;
        };
        FailableFunction<Integer, Number, Exception> narrowed = FailableFunction.narrow(source);
        assertSame(failure, assertThrows(IOException.class, () -> narrowed.applyOrThrow(1)));
    }

    @Test
    void operatorRetainsItsOperandAndResultType() {
        UnaryOperator<String> trim = String::trim;
        assertSame(trim, UnaryOperator.narrow(trim));
        assertThrows(NullPointerException.class, () -> UnaryOperator.narrow(null));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "BinFunction       | Integer, Integer, Object         | Integer, Integer, String",
        "TriFunction       | String, String, String, Integer  | Object, String, String, Integer",
        "UnaryOperator     | Object                           | String",
        "FailablePredicate | String, Exception                | String, IOException"
    })
    void rejectsUnsafeAssignmentsAtCompileTime(String type, String from, String to, @TempDir Path dir)
        throws IOException {
        String example = """
            import io.github.piscescup.pcommon.function.*;
            import io.github.piscescup.pcommon.function.failable.*;
            import java.io.IOException;
            class Example {
                %1$s<%2$s> source;
                %1$s<%3$s> target = %1$s.narrow(source);
            }
            """;
        // Compile a valid assignment first so that a broken classpath cannot make the test pass.
        assertCompiles(example.formatted(type, from, from), dir, true);
        assertCompiles(example.formatted(type, from, to), dir, false);
    }

    private static void assertCompiles(String source, Path dir, boolean expected) throws IOException {
        Path file = Files.writeString(dir.resolve("Example.java"), source);
        var errors = new ByteArrayOutputStream();
        int exitCode = ToolProvider.getSystemJavaCompiler().run(null, null, errors,
            "-proc:none", "-classpath", System.getProperty("java.class.path"), file.toString());
        assertEquals(expected ? 0 : 1, exitCode, errors::toString);
    }
}

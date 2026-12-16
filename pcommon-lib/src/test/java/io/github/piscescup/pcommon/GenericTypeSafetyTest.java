package io.github.piscescup.pcommon;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GenericTypeSafetyTest {
    @TempDir
    Path directory;

    @Test
    void runtimeClassesDoNotPromiseTheExactDeclaredType() throws IOException {
        String source = """
            import io.github.piscescup.pcommon.lang.reflect.ClassUtils;
            class Example {
                Number value = 1;
                Class<%s> type = ClassUtils.getClass(value);
            }
            """;
        assertCompiles(source.formatted("? extends Number"), true);
        assertCompiles(source.formatted("Number"), false);
    }

    @Test
    void genericAppendRequiresAnArrayWithAKnownRuntimeType() throws IOException {
        String source = """
            import io.github.piscescup.pcommon.util.ArrayUtils;
            class Example {
                static <T> T[] one(T[] base, T value) {
                    return %s;
                }
                String[] result = one(new String[0], "value");
            }
            """;
        assertCompiles(source.formatted("ArrayUtils.append(base, value)"), true);
        assertCompiles(source.formatted("ArrayUtils.addAll((T[]) null, value)"), false);
    }

    private void assertCompiles(String source, boolean expected) throws IOException {
        Path file = Files.writeString(directory.resolve("Example.java"), source);
        var errors = new ByteArrayOutputStream();
        int exitCode = ToolProvider.getSystemJavaCompiler().run(null, null, errors,
            "-proc:none", "-classpath", System.getProperty("java.class.path"), file.toString());
        assertEquals(expected ? 0 : 1, exitCode, errors::toString);
    }
}

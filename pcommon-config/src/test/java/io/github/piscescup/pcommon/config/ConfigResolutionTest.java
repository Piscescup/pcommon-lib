package io.github.piscescup.pcommon.config;

import io.github.piscescup.pcommon.config.source.ConfigSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static io.github.piscescup.pcommon.config.ConfigResolution.Stage.CONVERSION;
import static io.github.piscescup.pcommon.config.ConfigResolution.Stage.VALIDATION;
import static org.junit.jupiter.api.Assertions.*;

class ConfigResolutionTest {
    private static final String PORT = "server.port";
    private static final ConfigDefinition<Integer> DEFINITION = ConfigDefinition.integer(PORT)
        .withDefault(8080)
        .validate(port -> port >= 1 && port <= 65535, "port must be in range 1..65535");

    @Test
    void missingHasNoOriginAndInvokesNoCallbacks() throws IOException {
        var config = Config.builder().build();
        var definition = ConfigDefinition.<Integer>of(PORT, text -> fail("no raw input"))
            .validate(port -> fail("no value"), "unreachable");
        var result = config.resolve(definition);
        assertEquals(new ConfigResolution.Missing<Integer>(PORT), result);
        assertEquals(PORT, result.key());
        var failure = assertThrows(NoSuchElementException.class, result::getOrThrow);
        assertEquals(failure.getMessage(), assertThrows(NoSuchElementException.class,
            () -> config.get(definition)).getMessage());
        assertEquals(failure.getMessage(), assertThrows(NoSuchElementException.class,
            () -> config.trace(PORT)).getMessage());
    }

    @Test
    void conversionFailurePreservesMappedOriginAndTheLosingValues() throws IOException {
        var origin = ConfigOrigin.source("Environment", "SERVER_PORT", Map.of("note", "internal"));
        var environment = new ConfigSource() {
            @Override
            public String name() {
                return "Environment";
            }

            @Override
            public Map<String, ConfigEntry> load() {
                return Map.of(PORT, new ConfigEntry("bad-secret", origin));
            }
        };
        var config = Config.builder().defaults(Map.of(PORT, "9090")).source(environment).build();
        var failure = failure(config.resolve(DEFINITION));
        assertEquals(CONVERSION, failure.stage());
        assertEquals(PORT, failure.key());
        assertSame(origin, failure.origin());
        assertInstanceOf(NumberFormatException.class, failure.cause().orElseThrow());
        assertEquals("9090", config.trace(failure.key()).overridden().getFirst().value());
        assertEquals("bad-secret", config.trace(PORT).value());

        var thrown = assertThrows(ConfigResolutionException.class, failure::getOrThrow);
        assertSame(failure, thrown.failure().orElseThrow());
        assertSame(failure.cause().orElseThrow(), thrown.getCause());
        assertTrue(thrown.getMessage().contains(PORT));
        assertTrue(thrown.getMessage().contains("Environment"));
        assertTrue(thrown.getMessage().contains("SERVER_PORT"));
        assertFalse(thrown.getMessage().contains("bad-secret"));
        assertFalse(thrown.getMessage().contains("internal"));
        assertFalse(failure.toString().contains("bad-secret"));
        assertFalse(config.toString().contains("bad-secret"));
    }

    @Test
    void serializationPreservesExceptionMessageAndCauseButDropsStructuredFailure()
        throws IOException, ClassNotFoundException {
        var config = Config.builder().map("test", Map.of(PORT, "invalid")).build();
        var original = assertThrows(ConfigResolutionException.class, () -> config.get(DEFINITION));
        assertEquals(CONVERSION, original.failure().orElseThrow().stage());

        var bytes = new ByteArrayOutputStream();
        try (var output = new ObjectOutputStream(bytes)) {
            output.writeObject(original);
        }
        try (var input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            var restored = assertInstanceOf(ConfigResolutionException.class, input.readObject());
            assertTrue(restored.failure().isEmpty());
            assertEquals(original.getMessage(), restored.getMessage());
            var cause = assertInstanceOf(NumberFormatException.class, restored.getCause());
            assertEquals(original.getCause().getMessage(), cause.getMessage());
        }
    }

    @Test
    void distinguishesTwoFilesWithTheSameSourceNameAfterTheFilesChange(@TempDir Path directory) throws IOException {
        Path base = Files.writeString(directory.resolve("application.properties"), "server.port=9090");
        Path overrides = Files.writeString(directory.resolve("application-test.properties"), "server.port=bad");
        var config = Config.builder().properties(base).properties(overrides).build();
        Files.writeString(overrides, "server.port=10000");

        var failure = failure(config.resolve(DEFINITION));
        var origin = assertInstanceOf(ConfigOrigin.Source.class, failure.origin());
        assertEquals(CONVERSION, failure.stage());
        assertEquals(overrides.toString(), origin.attributes().get("path"));
        var earlier = config.trace(PORT).overridden().getFirst();
        assertEquals(earlier.origin().sourceName(), origin.sourceName());
        assertEquals(base.toString(), earlier.origin().attributes().get("path"));
        assertEquals("9090", earlier.value());
        var thrown = assertThrows(ConfigResolutionException.class, () -> config.get(DEFINITION));
        assertSame(origin, thrown.failure().orElseThrow().origin());
    }

    @Test
    void rejectedValueCannotFallBackToEarlierEntryOrDefinition() throws IOException {
        var config = Config.builder().defaults(Map.of(PORT, "9090")).map("deployment", Map.of(PORT, "0")).build();
        var thrown = assertThrows(ConfigResolutionException.class, () -> config.get(DEFINITION));
        var failure = thrown.failure().orElseThrow();
        assertEquals(VALIDATION, failure.stage());
        assertSame(config.trace(PORT).origin(), failure.origin());
        assertEquals("deployment", failure.origin().sourceName());
        assertTrue(thrown.getMessage().contains("port must be in range 1..65535"));
        assertNull(thrown.getCause());
        assertTrue(failure.cause().isEmpty());
    }

    @Test
    void failureOfADefinitionDefaultIsDistinguishableFromASourceFailure() throws IOException {
        var empty = Config.builder().build();
        var thrown = assertThrows(ConfigResolutionException.class, () -> empty.get(DEFINITION.withDefault(-1)));
        assertEquals(new ConfigOrigin.Definition(PORT), thrown.failure().orElseThrow().origin());
        assertTrue(thrown.getMessage().contains("ConfigDefinition Default"));
        assertThrows(NoSuchElementException.class, () -> empty.trace(PORT));
    }

    @Test
    void trapsCallbackExceptionsAtTheRightStageAndNeverRerunsTheCallbackWhenUnwrapping() throws IOException {
        var config = Config.builder().map("test", Map.of(PORT, "10")).build();
        var attempts = new AtomicInteger();
        var problem = new IllegalStateException("private input");
        var definition = ConfigDefinition.integer(PORT).validate(value -> {
            attempts.incrementAndGet();
            throw problem;
        }, "validation failed");
        var failure = failure(config.resolve(definition));
        assertEquals(VALIDATION, failure.stage());
        assertSame(problem, failure.cause().orElseThrow());
        var thrown = assertThrows(ConfigResolutionException.class, failure::getOrThrow);
        assertSame(problem, thrown.getCause());
        assertFalse(thrown.getMessage().contains(problem.getMessage()));
        assertEquals(1, attempts.get());

        var nullValue = ConfigDefinition.<Integer>of(PORT, text -> null)
            .validate(value -> fail("no value to validate"), "unreachable");
        var conversion = failure(config.resolve(nullValue));
        assertEquals(CONVERSION, conversion.stage());
        assertInstanceOf(NullPointerException.class, conversion.cause().orElseThrow());
    }

    @Test
    void propagatesErrorsFromConvertersAndValidators() throws IOException {
        var config = Config.builder().defaults(Map.of(PORT, "1")).build();
        var error = new AssertionError("unexpected");
        var conversion = ConfigDefinition.of(PORT, text -> { throw error; });
        var validation = DEFINITION.validate(port -> { throw error; }, "error");
        assertSame(error, assertThrows(AssertionError.class, () -> config.resolve(conversion)));
        assertSame(error, assertThrows(AssertionError.class, () -> config.resolve(validation)));
    }

    @Test
    void successHidesValuesInDiagnosticsWithoutChangingTheValue() throws IOException {
        var config = Config.builder().defaults(Map.of("password", "private")).build();
        var result = config.resolve(ConfigDefinition.string("password"));
        assertEquals("private", result.getOrThrow());
        assertEquals("Success[key=password, value=<redacted>]", result.toString());
    }

    @Test
    void directlyConstructedResultsRejectNullComponents() {
        var origin = new ConfigOrigin.Definition(PORT);
        assertThrows(NullPointerException.class, () -> new ConfigResolution.Missing<>(null));
        assertThrows(NullPointerException.class, () -> new ConfigResolution.Success<>(null, 1, origin));
        assertThrows(NullPointerException.class, () -> new ConfigResolution.Success<>(PORT, null, origin));
        assertThrows(NullPointerException.class, () -> new ConfigResolution.Success<>(PORT, 1, null));
        assertThrows(NullPointerException.class,
            () -> new ConfigResolution.Failure<>(null, origin, VALIDATION, "rule", Optional.empty()));
        assertThrows(NullPointerException.class,
            () -> new ConfigResolution.Failure<>(PORT, null, VALIDATION, "rule", Optional.empty()));
        assertThrows(NullPointerException.class,
            () -> new ConfigResolution.Failure<>(PORT, origin, null, "rule", Optional.empty()));
        assertThrows(NullPointerException.class,
            () -> new ConfigResolution.Failure<>(PORT, origin, VALIDATION, null, Optional.empty()));
        assertThrows(NullPointerException.class,
            () -> new ConfigResolution.Failure<>(PORT, origin, VALIDATION, "rule", null));
    }

    private static <T> ConfigResolution.Failure<T> failure(ConfigResolution<T> resolution) {
        if (resolution instanceof ConfigResolution.Failure<T> failure) return failure;
        return fail("Expected a failure but got " + resolution);
    }
}

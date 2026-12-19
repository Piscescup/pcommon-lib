package io.github.piscescup.pcommon.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ConfigConversionTest {
    private enum Profile { FAST, slow, HöHE }
    private enum Ambiguous { ON, on }

    @Test
    void parsesJdkTypesWithoutChangingInputSemantics() throws IOException {
        var config = Config.builder().defaults(Map.of(
            "long", "-12345678901", "rate", "0.25", "int", "123456789012345678901234567890",
            "decimal", "0.1000000000000000000001230", "delay", "PT2M", "path", "config/local",
            "uri", "https://example.test/a?q=1", "bad", "not-a-number")).build();
        assertEquals(-12345678901L, config.get(ConfigDefinition.longValue("long")));
        assertEquals(0.25, config.get(ConfigDefinition.doubleValue("rate")));
        assertEquals(new BigInteger("123456789012345678901234567890"), config.get(ConfigDefinition.bigInteger("int")));
        assertEquals(new BigDecimal("0.1000000000000000000001230"), config.get(ConfigDefinition.bigDecimal("decimal")));
        assertEquals(Duration.ofMinutes(2), config.get(ConfigDefinition.duration("delay")));
        assertEquals(Path.of("config", "local"), config.get(ConfigDefinition.path("path")));
        assertEquals(URI.create("https://example.test/a?q=1"), config.get(ConfigDefinition.uri("uri")));
        assertThrows(ConfigResolutionException.class, () -> config.get(ConfigDefinition.longValue("bad")));
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void enumMatchingFoldsOnlyAsciiLettersAndRejectsAmbiguousDeclarations() throws IOException {
        var config = Config.builder().defaults(Map.of(
            "a", "FAST", "b", "SlOw", "c", "HÖhe", "d", "Höhe", "e", "1")).build();
        assertEquals(Profile.FAST, config.get(ConfigDefinition.enumeration("a", Profile.class)));
        assertEquals(Profile.slow, config.get(ConfigDefinition.enumeration("b", Profile.class, true)));
        assertEquals(Profile.HöHE, config.get(ConfigDefinition.enumeration("d", Profile.class, true)));
        assertThrows(ConfigResolutionException.class,
            () -> config.get(ConfigDefinition.enumeration("e", Profile.class, true)));
        assertThrows(ConfigResolutionException.class, () -> config.get(ConfigDefinition.enumeration("b", Profile.class)));
        assertThrows(ConfigResolutionException.class,
            () -> config.get(ConfigDefinition.enumeration("c", Profile.class, true)));
        assertThrows(IllegalArgumentException.class, () -> ConfigDefinition.enumeration("a", Ambiguous.class, true));
        assertThrows(IllegalArgumentException.class, () -> ConfigDefinition.enumeration("a", (Class) String.class));
    }

    @Test
    void literalMultiCharacterDelimitersPreserveOrderAndEmptyFields() throws IOException {
        var config = Config.builder().defaults(Map.of("items", "|| b ||  ||a|| b ||", "empty", "")).build();
        var list = config.get(ConfigDefinition.list("items", "||"));
        assertEquals(List.of("", " b ", "  ", "a", " b ", ""), list);
        var set = config.get(ConfigDefinition.set("items", "||"));
        assertEquals(List.of("", " b ", "  ", "a"), List.copyOf(set));
        assertEquals(List.of("b", "a", "b"), config.get(ConfigDefinition.list("items", "||", true, true)));
        assertEquals(List.of("b", "a"), List.copyOf(config.get(ConfigDefinition.set("items", "||", true, true))));
        assertEquals(List.of(""), config.get(ConfigDefinition.list("empty", "|")));
        assertEquals(List.of(), config.get(ConfigDefinition.list("empty", "|", false, true)));
        assertThrows(UnsupportedOperationException.class, list::clear);
        assertThrows(UnsupportedOperationException.class, set::clear);
        assertThrows(IllegalArgumentException.class, () -> ConfigDefinition.list("items", ""));
        assertThrows(NullPointerException.class, () -> ConfigDefinition.set("items", null));
    }

    @Test
    void explicitBlankAndTrimPoliciesRespectPrecedenceAndDefaults() throws IOException {
        var config = Config.builder().defaults(Map.of("a", "old", "b", " 42 "))
            .map("deployment", Map.of("a", " \t")).build();
        var raw = ConfigDefinition.string("a");
        assertEquals(" \t", config.get(raw));
        assertEquals("", config.get(raw.trim()));
        assertInstanceOf(ConfigResolution.Missing.class, config.resolve(raw.blankAsMissing()));
        assertEquals("default", config.get(raw.withDefault("default").blankAsMissing()));
        assertEquals("old", config.trace("a").overridden().getFirst().value());
        assertEquals(42, config.get(ConfigDefinition.integer("b").trim().blankAsMissing()));
        assertEquals(" 42 ", config.trace("b").value());
        assertEquals(" default ", config.get(ConfigDefinition.string("c").blankAsMissing()
            .trim().withDefault(" default ")));
        assertInstanceOf(ConfigResolution.Missing.class, config.resolve(ConfigDefinition.string("c").trim()));
    }

    @Test
    void mappedDefaultsAreLazyAndRulesKeepTheirStage() throws IOException {
        var count = new AtomicInteger();
        var number = ConfigDefinition.string("a").trim().withDefault("123").map(s -> {
            count.incrementAndGet();
            return Integer.valueOf(s);
        }).validate(n -> n > 0, "positive");
        assertEquals(0, count.get());
        var empty = Config.builder().build();
        assertEquals(123, empty.get(number));
        assertEquals(1, count.get());
        assertEquals(Optional.of(123), number.defaultValue());
        assertEquals(99, empty.get(number.withDefault(99)));
        assertEquals(2, count.get());
        var config = Config.builder().defaults(Map.of("a", "-1", "b", "not a number")).build();
        var failed = assertInstanceOf(ConfigResolution.Failure.class, config.resolve(number.map(String::valueOf)));
        assertEquals(ConfigResolution.Stage.VALIDATION, failed.stage());
        assertSame(config.trace("a").origin(), failed.origin());
        var malformed = ConfigDefinition.string("b").map(Integer::valueOf);
        assertTrue(malformed.defaultValue().isEmpty());
        assertTrue(malformed.toString().contains("hasDefault=false"));
        assertInstanceOf(ConfigResolution.Missing.class, empty.resolve(malformed));
        assertEquals(ConfigResolution.Stage.CONVERSION,
            assertInstanceOf(ConfigResolution.Failure.class, config.resolve(malformed)).stage());
        assertInstanceOf(ConfigResolution.Failure.class, config.resolve(ConfigDefinition.string("a").map(_ -> null)));
        assertThrows(NullPointerException.class, () -> number.map(null));
    }
}

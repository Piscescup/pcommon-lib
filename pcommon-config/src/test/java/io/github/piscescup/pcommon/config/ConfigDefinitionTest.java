package io.github.piscescup.pcommon.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Predicate;

import static io.github.piscescup.pcommon.config.ConfigResolution.Stage.CONVERSION;
import static io.github.piscescup.pcommon.config.ConfigResolution.Stage.VALIDATION;
import static org.junit.jupiter.api.Assertions.*;

class ConfigDefinitionTest {
    @Test
    void preservesRawStringsAndAllowsDifferentInterpretationsOfOneKey() throws IOException {
        var config = Config.builder().defaults(Map.of("port", " 8080 ", "empty", "", "delay", "PT5S")).build();
        assertEquals(" 8080 ", config.get(ConfigDefinition.string("port")));
        assertEquals("", config.get(ConfigDefinition.string("empty").withDefault("fallback")));
        assertInstanceOf(ConfigResolution.Failure.class, config.resolve(ConfigDefinition.integer("port")));
        var trimmedPort = ConfigDefinition.of("port", text -> Integer.parseInt(text.strip()));
        assertEquals(8080, config.get(trimmedPort));
        assertEquals(Duration.ofSeconds(5), config.get(ConfigDefinition.of("delay", Duration::parse)));
        assertEquals(" 8080 ", config.trace("port").value());
    }

    @Test
    void booleanConversionIgnoresOnlyAsciiCase() throws IOException {
        var config = Config.builder().map("flags", Map.of(
            "yes", "TrUe", "no", "FALSE", "mixed", "FaLsE",
            "typo", "ture", "blank", "", "spaced", " true ", "longS", "fal\u017Fe")).build();
        assertTrue(config.get(ConfigDefinition.bool("yes")));
        assertFalse(config.get(ConfigDefinition.bool("no")));
        assertFalse(config.get(ConfigDefinition.bool("mixed")));
        for (var key : List.of("typo", "blank", "spaced", "longS")) {
            var result = config.resolve(ConfigDefinition.bool(key).withDefault(false));
            var failure = assertInstanceOf(ConfigResolution.Failure.class, result);
            assertEquals(CONVERSION, failure.stage());
            assertSame(config.trace(key).origin(), failure.origin());
        }
    }

    @Test
    void derivingNewDefinitionsLeavesEarlierDefaultsAndRulesUntouched() throws IOException {
        var empty = Config.builder().build();
        var required = ConfigDefinition.integer("port");
        var original = required.withDefault(8080);
        var changed = original.withDefault(0);
        var checked = changed.validate(port -> port > 0, "must be positive");
        assertEquals("port", required.key());
        assertTrue(required.defaultValue().isEmpty());
        assertEquals(Optional.of(8080), original.defaultValue());
        assertInstanceOf(ConfigResolution.Missing.class, empty.resolve(required));
        assertEquals(8080, empty.get(original));
        assertEquals(0, empty.get(changed));
        var failure = assertInstanceOf(ConfigResolution.Failure.class, empty.resolve(checked));
        assertEquals(VALIDATION, failure.stage());
        assertEquals(new ConfigOrigin.Definition("port"), failure.origin());
        assertEquals("must be positive", failure.message());
        assertTrue(failure.cause().isEmpty());
        assertEquals(8081, empty.get(checked.withDefault(8081)));
    }

    @Test
    void typedFallbackSkipsConversionAndRunsRulesOnlyWhenSelected() throws IOException {
        var conversions = new AtomicInteger();
        var validations = new ArrayList<Integer>();
        var definition = ConfigDefinition.of("port", value -> {
            conversions.incrementAndGet();
            return Integer.parseInt(value);
        }).validate(value -> {
            validations.add(value);
            return true;
        }, "observed").withDefault(8080);

        var empty = Config.builder().build();
        var fallback = empty.resolve(definition);
        assertEquals(new ConfigResolution.Success<>("port", 8080, new ConfigOrigin.Definition("port")), fallback);
        assertEquals(8080, fallback.getOrThrow());
        assertEquals(0, conversions.get());
        assertEquals(List.of(8080), validations);

        var config = Config.builder().defaults(Map.of("port", "9090")).build();
        var result = config.resolve(definition);
        assertEquals(new ConfigResolution.Success<>("port", 9090, config.trace("port").origin()), result);
        assertEquals(9090, result.getOrThrow());
        assertEquals(9090, result.getOrThrow());
        assertEquals(1, conversions.get());
        assertEquals(9090, config.get(definition));
        assertEquals(2, conversions.get());
        assertEquals(List.of(8080, 9090, 9090), validations);
    }

    @Test
    void validatesInOrderAndStopsAtFirstRejection() throws IOException {
        var visits = new ArrayList<Integer>();
        Predicate<Number> positive = value -> {
            visits.add(1);
            return value.intValue() > 0;
        };
        var port = ConfigDefinition.integer("port")
            .validate(positive, "must be positive")
            .validate(value -> {
                visits.add(2);
                return value <= 65535;
            }, "port too large")
            .validate(value -> fail("should stop at the first failure"), "unreachable");
        var config = Config.builder().defaults(Map.of("port", "65536")).build();
        var failure = assertInstanceOf(ConfigResolution.Failure.class, config.resolve(port));
        assertEquals("port too large", failure.message());
        assertEquals(List.of(1, 2), visits);
    }

    @Test
    void allowsBroaderInputTypesAndNarrowerConverterResults() throws IOException {
        Function<CharSequence, Integer> length = CharSequence::length;
        ConfigDefinition<Number> definition = ConfigDefinition.of("name", length);
        var config = Config.builder().defaults(Map.of("name", "abc")).build();
        assertEquals(3, config.get(definition));
    }

    @Test
    void rejectsNullArgumentsAndHidesDefaultValuesAndRuleMessages() {
        var definition = ConfigDefinition.string("password");
        assertThrows(NullPointerException.class, () -> ConfigDefinition.string(null));
        assertThrows(NullPointerException.class, () -> ConfigDefinition.of("key", null));
        assertThrows(NullPointerException.class, () -> definition.withDefault(null));
        assertThrows(NullPointerException.class, () -> definition.validate(null, "rule"));
        assertThrows(NullPointerException.class, () -> definition.validate(value -> true, null));
        var secret = definition.withDefault("sensitive").validate(value -> true, "private");
        assertEquals("ConfigDefinition[key=password, hasDefault=true, rules=1]", secret.toString());
    }
}

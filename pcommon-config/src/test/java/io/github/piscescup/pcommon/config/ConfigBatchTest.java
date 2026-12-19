package io.github.piscescup.pcommon.config;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ConfigBatchTest {
    @Test
    void retainsEveryProblemWithoutPrintingValuesOrSuppressingSuccesses() throws Exception {
        var config = Config.builder().defaults(Map.of("invalid", "secret", "port", "-1", "name", "ok")).build();
        var calls = new AtomicInteger();
        var name = ConfigDefinition.of("name", text -> {
            calls.incrementAndGet();
            return text;
        });
        var definitions = List.of(name, ConfigDefinition.integer("invalid"), ConfigDefinition.string("missing"),
            ConfigDefinition.integer("port").validate(port -> port > 0, "sensitive rule"),
            ConfigDefinition.string("port"));
        var results = config.resolveAll(definitions);
        assertEquals(1, calls.get());
        assertEquals(5, results.size());
        assertEquals("ok", results.getFirst().getOrThrow());
        assertEquals("-1", results.getLast().getOrThrow());
        assertThrows(UnsupportedOperationException.class, results::clear);
        var failure = assertThrows(ConfigValidationException.class, () -> config.validateAll(definitions));
        assertEquals(2, calls.get());
        assertEquals(List.of("invalid", "missing", "port"),
            failure.problems().stream().map(ConfigResolution::key).toList());
        assertSame(config.trace("invalid").origin(),
            assertInstanceOf(ConfigResolution.Failure.class, failure.problems().getFirst()).origin());
        assertInstanceOf(ConfigResolution.Missing.class, failure.problems().get(1));
        assertEquals(ConfigResolution.Stage.VALIDATION,
            assertInstanceOf(ConfigResolution.Failure.class, failure.problems().getLast()).stage());
        assertFalse(failure.getMessage().contains("secret"));
        assertFalse(failure.getMessage().contains("sensitive rule"));
        assertThrows(UnsupportedOperationException.class, failure.problems()::clear);
        assertThrows(NullPointerException.class, () -> config.resolveAll(Arrays.asList(name, null)));
        assertEquals(2, calls.get());
        var values = config.validateAll(List.of(name));
        assertEquals("ok", values.getFirst().value());
        assertThrows(UnsupportedOperationException.class, values::clear);
        assertEquals(List.of(), config.validateAll(List.of()));

        var bytes = new ByteArrayOutputStream();
        try (var out = new ObjectOutputStream(bytes)) {
            out.writeObject(failure);
        }
        try (var in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            assertTrue(((ConfigValidationException) in.readObject()).problems().isEmpty());
        }
    }

    @Test
    void expandsOnlyWinnersAndKeepsOriginsAcrossScopes() throws IOException {
        var base = new LinkedHashMap<String, String>();
        base.put("server.url", "https://${host}:${server.port}/${path:api:v1}/${host}");
        base.put("server.port", "${broken}");
        base.put("host", "${domain}");
        base.put("domain", "localhost");
        base.put("server.empty", "");
        base.put("test", "${server.empty:ignored}${missing:}");
        var builder = Config.builder().defaults(base).map("override", Map.of("server.port", "8080"));
        var literal = builder.build();
        assertEquals(base.get("server.url"), literal.get(ConfigDefinition.string("server.url")));
        assertSame(literal.trace("host").effective(), literal.effective("host"));
        var config = builder.enableInterpolation().build();
        assertEquals("", config.effective("test").value());
        assertSame(config, config.scope(""));
        var server = config.scope("server.");
        assertEquals(List.of("url", "port", "empty"), List.copyOf(server.keys()));
        assertEquals("url", server.trace("url").key());
        assertEquals("server.url", server.trace("url").origin().originalKey());
        assertSame(config.trace("server.port").effective(), server.trace("port").effective());
        assertEquals(config.trace("server.port").entries(), server.trace("port").entries());
        assertEquals(base.get("server.url"), server.trace("url").value());
        assertEquals("https://localhost:8080/api:v1/localhost", server.get(ConfigDefinition.string("url")));
        var refs = server.effective("url").origin().references();
        assertEquals(List.of("host", "server.port"), List.copyOf(refs.keySet()));
        assertEquals("override", refs.get("server.port").sourceName());
        assertSame(config.trace("domain").origin(), refs.get("host").references().get("domain"));
        assertThrows(UnsupportedOperationException.class, refs::clear);
        assertThrows(java.util.NoSuchElementException.class, () -> server.effective("domain"));
        assertTrue(server.scope("unknown.").keys().isEmpty());
    }

    @Test
    void rejectsCyclesMalformedPlaceholdersAndExpansionOverflows() throws IOException {
        for (String raw : List.of("${}", "${:fallback}", "${missing}", "${x", "${x:${nested}}", "${self}")) {
            assertThrows(IllegalArgumentException.class,
                () -> Config.builder().defaults(Map.of("self", raw)).enableInterpolation().build());
        }
        var cycle = Map.of("x", "${y}", "y", "${x}");
        assertThrows(IllegalArgumentException.class, () -> Config.builder().defaults(cycle).enableInterpolation().build());
        var large = Config.builder().defaults(Map.of("x", "abcd", "y", "${x}${x}"));
        assertThrows(IllegalArgumentException.class, () -> large.enableInterpolation(2, 7).build());
        assertEquals("abcdabcd", large.enableInterpolation(2, 8).build().effective("y").value());
        var keys = new LinkedHashMap<String, String>();
        keys.put("x", "yes");
        keys.put("y", "${x}");
        keys.put("z", "${y}");
        assertThrows(IllegalArgumentException.class, () -> Config.builder().defaults(keys)
            .enableInterpolation(2, 10).build());
        assertThrows(IllegalArgumentException.class, () -> Config.builder().defaults(keys.reversed())
            .enableInterpolation(2, 10).build());
        assertThrows(IllegalArgumentException.class, () -> large.enableInterpolation(0, 1));
        assertThrows(IllegalArgumentException.class, () -> large.enableInterpolation(257, 1));
        assertThrows(IllegalArgumentException.class, () -> large.enableInterpolation(1, -1));
    }

    @Test
    void comparesSharedDependencyGraphsWithoutExpandingEveryPath() throws IOException {
        var values = new LinkedHashMap<String, String>();
        values.put("a0", "");
        values.put("b0", "");
        for (int i = 1; i <= 60; i++) {
            String expression = "${a" + (i - 1) + "}${b" + (i - 1) + "}";
            values.put("a" + i, expression);
            values.put("b" + i, expression);
        }
        var first = Config.builder().defaults(values).enableInterpolation().build().effective("a60").origin();
        var second = Config.builder().defaults(values).enableInterpolation().build().effective("a60").origin();
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertEquals(first, first);
        assertFalse(first.equals("a60"));
        var changed = Config.builder().defaults(values).map("other", Map.of("a0", ""))
            .enableInterpolation().build().effective("a60").origin();
        assertNotEquals(first, changed);
        assertNotEquals(first, ConfigOrigin.source("Defaults", "a60"));
        assertNotEquals(ConfigOrigin.source("x", "a"), ConfigOrigin.source("x", "b"));
        assertNotEquals(ConfigOrigin.source("x", "a"), ConfigOrigin.source("x", "a", Map.of("path", "p")));
    }
}

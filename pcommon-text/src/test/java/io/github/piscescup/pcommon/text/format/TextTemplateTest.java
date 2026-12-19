package io.github.piscescup.pcommon.text.format;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TextTemplateTest {
    @Test
    void keepsUnrecognizedEscapesAndTrailingBackslashesLiteral() {
        var template = TextTemplate.of("C:\\logs\\file-${id}\\");
        assertEquals("C:\\logs\\file-42\\", template.render(Map.of("id", 42)));
        assertThrows(IllegalArgumentException.class, () -> TextTemplate.builder().prefix("\\{"));
    }

    @Test
    void canReuseThousandsOfAdjacentPlaceholdersAfterALateResolverFailure() {
        var template = TextTemplate.of("${value}".repeat(8192));
        var calls = new AtomicInteger();
        var failure = new IllegalStateException("resolver failed");
        assertSame(failure, assertThrows(IllegalStateException.class, () -> template.render(key -> {
            if (calls.incrementAndGet() == 8191) throw failure;
            return "old";
        })));
        assertEquals(8191, calls.get());
        assertEquals("${other}".repeat(8192), template.render(Map.of("value", "${other}")));
    }

    @Test
    void rendersACompiledTemplateWithDifferentInputs() {
        var template = TextTemplate.of("Hello, ${ name :Guest}! v${version}");
        assertEquals("Hello, Java! v25", template.render(Map.of("name", "Java", "version", 25)));
        assertEquals("Hello, Guest! v1", template.render(Map.of("version", 1)));
        assertEquals("Hello, ! v2", template.render(Map.of("name", "", "version", 2)));
        assertEquals("", TextTemplate.of("").render(Map.of()));
    }

    @Test
    void resolvesInOrderAndUsesFallbackForNull() {
        var count = new AtomicInteger();
        var template = TextTemplate.of("${x}${x} ${url:https://example.org}${optional:}");
        assertEquals("12 https://example.org", template.render(key ->
            key.equals("x") ? count.incrementAndGet() : null));
        assertEquals(2, count.get());
    }

    @Test
    void keepsEscapedDelimitersAndVariableValuesLiteral() {
        var template = TextTemplate.of("\\${name} \\\\${name} ${value}");
        assertEquals("${name} \\A ${name}$1", template.render(Map.of("name", "A", "value", "${name}$1")));
    }

    @Test
    void usesLiteralCustomDelimitersAndSnapshotsTheBuilder() {
        var builder = TextTemplate.builder().prefix("{{").suffix("}}");
        var template = builder.build("{{name}} \\{{name}} {{missing:ok}}");
        builder.prefix("[[").suffix("]]");
        assertEquals("Java {{name}} ok", template.render(Map.of("name", "Java")));
        assertEquals("ok", builder.build("[[x:ok]]").render(Map.of()));
    }

    @Test
    void distinguishesParseErrorsFromRequiredValuesMissingAtRenderTime() {
        assertThrows(IllegalArgumentException.class, () -> TextTemplate.of("${ x"));
        assertThrows(IllegalArgumentException.class, () -> TextTemplate.of("${ :default}"));
        assertThrows(IllegalArgumentException.class, () -> TextTemplate.of("${outer:${inner}}"));
        assertThrows(IllegalArgumentException.class, () -> TextTemplate.builder().prefix(""));
        assertThrows(IllegalArgumentException.class, () -> TextTemplate.builder().suffix(""));
        var template = TextTemplate.of("${required}");
        assertThrows(IllegalArgumentException.class, () -> template.render(Map.of()));
        assertThrows(IllegalArgumentException.class, () -> template.render(key -> null));
    }

    @Test
    void listsNamesAndReportsEveryMissingVariableBeforeRendering() {
        var template = TextTemplate.of("${a:ok}${b}${a}${c:}${b}${d}\\${literal}");
        assertEquals(java.util.List.of("a", "b", "c", "d"), java.util.List.copyOf(template.placeholderNames()));
        assertEquals(java.util.List.of("a", "b", "d"), java.util.List.copyOf(template.requiredPlaceholderNames()));
        var values = new java.util.HashMap<String, Object>();
        values.put("b", null);
        values.put("d", 4);
        assertEquals(java.util.List.of("a", "b"), java.util.List.copyOf(template.missingVariables(values)));
        var failure = assertThrows(IllegalArgumentException.class, () -> template.renderStrict(values));
        assertEquals("Missing variables a, b", failure.getMessage());
        assertThrows(UnsupportedOperationException.class, () -> template.placeholderNames().clear());
        assertThrows(UnsupportedOperationException.class, () -> template.requiredPlaceholderNames().clear());
        assertThrows(UnsupportedOperationException.class, () -> template.missingVariables(values).clear());
        values.put("a", "");
        values.put("b", 2);
        assertEquals("224${literal}", template.renderStrict(values));
        assertThrows(NullPointerException.class, () -> TextTemplate.of("").renderStrict(null));
    }
}

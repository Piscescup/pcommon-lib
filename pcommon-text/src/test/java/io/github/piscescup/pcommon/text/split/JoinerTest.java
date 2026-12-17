package io.github.piscescup.pcommon.text.split;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JoinerTest {
    @Test
    void joinsVarargsIterableAndIteratorWithTheSameRules() {
        var joiner = Joiner.on(", ").prefix("[").suffix("]");
        assertEquals("[1, 2, 3]", joiner.join(1, 2, 3));
        assertEquals("[1, 2, 3]", joiner.join(List.of(1, 2, 3)));
        assertEquals("[1, 2, 3]", joiner.join(List.of(1, 2, 3).iterator()));
        assertEquals("[]", joiner.join());
        assertEquals("a$b", Joiner.on('$').join("a", "b"));
    }

    @Test
    void keepsNullPoliciesImmutableAndMutuallyExclusive() {
        var joiner = Joiner.on('|');
        var values = Arrays.asList(null, "A", null, "B", null);
        assertEquals("A|B", joiner.skipNulls().join(values));
        assertEquals("?|A|?|B|?", joiner.useForNull("?").join(values));
        assertEquals("", joiner.skipNulls().join(null, null));
        assertThrows(NullPointerException.class, () -> joiner.join(values));
        assertThrows(IllegalStateException.class, () -> joiner.skipNulls().useForNull("?"));
        assertThrows(IllegalStateException.class, () -> joiner.useForNull("?").skipNulls());
    }

    @Test
    void joinsMapsInIterationOrderApplyingEntryLevelNullHandling() {
        var map = new LinkedHashMap<String, Object>();
        map.put("name", "Java");
        map.put("empty", null);
        map.put(null, 3);
        map.put("version", 25);
        var joiner = Joiner.on('&');
        assertEquals("name=Java&version=25", joiner.skipNulls().withKeyValueSeparator('=').join(map));
        assertEquals("[name:Java&empty:?&?:3&version:25]",
            joiner.prefix("[").suffix("]").useForNull("?").withKeyValueSeparator(":").join(map));
        assertThrows(NullPointerException.class, () -> joiner.withKeyValueSeparator('=').join(map));
    }
}

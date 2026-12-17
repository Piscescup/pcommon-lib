package io.github.piscescup.pcommon.lang.entry;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EntryTest {
    @Test
    void preservesNullComponentsAndOrderInUnmodifiableLists() {
        var entries = List.<Entry>of(
            new BinEntry<>(null, 2),
            new TriEntry<>(null, 2, "three"),
            new QuadEntry<>(null, 2, "three", null),
            new QuinEntry<>(null, 2, "three", null, 5L)
        );
        var expected = Arrays.asList(null, 2, "three", null, 5L);
        for (var entry : entries) {
            var components = entry.toList();
            assertEquals(expected.subList(0, entry.arity()), components);
            assertThrows(UnsupportedOperationException.class, () -> components.set(0, null));
            assertThrows(UnsupportedOperationException.class, components::clear);
        }
    }
}

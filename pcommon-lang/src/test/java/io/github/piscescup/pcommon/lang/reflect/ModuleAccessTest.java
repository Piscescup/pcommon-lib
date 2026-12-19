package io.github.piscescup.pcommon.lang.reflect;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.module.ModuleFinder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.spi.ToolProvider;

import static org.junit.jupiter.api.Assertions.*;

class ModuleAccessTest {
    @Test
    void readsExportedPropertiesOfANamedConsumerWithoutAddingAReverseReadEdge(@TempDir Path dir) throws Exception {
        var library = Path.of(AccessorRef.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var descriptor = Files.writeString(dir.resolve("module-info.java"), """
            module example.client {
                requires io.github.piscescup.pcommon.lang;
                exports example;
            }
            """);
        var hidden = Files.writeString(dir.resolve("Hidden.java"), """
            package internal;
            public record Hidden(String id) {}
            """);
        var source = Files.writeString(dir.resolve("Item.java"), """
            package example;
            import io.github.piscescup.pcommon.lang.reflect.*;
            import java.util.List;

            public record Item(String id) {
                public static final int NUMBER = 42;

                public static List<?> read() {
                    var item = new Item("ok");
                    var properties = PropertyUtils.getReadableProperties(Item.class);
                    return List.of(properties.stream().map(Property::name).toList(),
                        properties.stream().map(p -> p.get(item)).toList(),
                        AccessorRef.method("id").resolve(Item.class).get(item),
                        AccessorRef.field("NUMBER").resolveStatic(Item.class).get());
                }
            }
            """);
        var classes = dir.resolve("classes");
        int status = ToolProvider.findFirst("javac").orElseThrow().run(System.out, System.err, "-proc:none",
            "--module-path", library.toString(), "-d", classes.toString(),
            descriptor.toString(), source.toString(), hidden.toString());
        assertEquals(0, status);
        var boot = ModuleLayer.boot();
        var config = boot.configuration().resolve(ModuleFinder.of(library, classes), ModuleFinder.of(),
            Set.of("example.client"));
        var layer = boot.defineModulesWithOneLoader(config, ClassLoader.getPlatformClassLoader());
        var client = layer.findModule("example.client").orElseThrow();
        var lang = layer.findModule("io.github.piscescup.pcommon.lang").orElseThrow();
        assertFalse(lang.canRead(client));
        var item = client.getClassLoader().loadClass("example.Item");
        assertEquals(List.of(List.of("id"), List.of("ok"), "ok", 42), item.getMethod("read").invoke(null));
        var internal = client.getClassLoader().loadClass("internal.Hidden");
        assertTrue(PropertyUtils.getReadableProperties(internal).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> AccessorRef.method("id").resolve(internal));
        assertFalse(lang.canRead(client));
    }
}

package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.io.FileUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TemporaryResourceTest {
    @Test
    void removesTheTreeOnceEvenOnExceptionalExit(@TempDir Path root) throws IOException {
        var temp = TempDirectory.create(root, "tree-");
        assertThrows(IOException.class, () -> {
            try (temp) {
                FileUtils.writeUtf8(temp.resolve("nested/child"), "hello");
                assertThrows(IllegalArgumentException.class, () -> temp.resolve("../outside"));
                assertThrows(IllegalArgumentException.class, () -> temp.resolve(root.toString()));
                assertThrows(IllegalArgumentException.class, () -> temp.resolve("."));
                throw new IOException("failed");
            }
        });
        assertThrows(IllegalStateException.class, () -> temp.resolve("child"));
        assertFalse(Files.exists(temp.path()));
        Files.createDirectory(temp.path());
        temp.close();
        assertTrue(Files.exists(temp.path()));
    }

    @Test
    void allowsAnAlreadyDeletedFileAndDoesNotDeleteItsReplacement() throws IOException {
        try (var temp = TempDirectory.create("tree-")) {
            var file = TempFile.create(temp.path(), "temp-", ".txt");
            assertTrue(Files.isRegularFile(file.path()));
            Files.delete(file.path());
            file.close();
            Files.writeString(file.path(), "new");
            file.close();
            assertEquals("new", Files.readString(file.path()));
        }
    }
}

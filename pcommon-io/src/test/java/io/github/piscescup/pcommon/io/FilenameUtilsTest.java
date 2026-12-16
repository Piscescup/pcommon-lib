package io.github.piscescup.pcommon.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FilenameUtilsTest {
    @ParameterizedTest
    @CsvSource({
        "archive.tar.gz, archive.tar.gz, archive.tar, gz",
        "dir.v1/README, README, README, ''",
        "/home/.gitignore, .gitignore, .gitignore, ''",
        ".env.local, .env.local, .env, local",
        "...hidden, ...hidden, ...hidden, ''",
        "a/filename., filename., filename, ''",
        "文件名称.txt, 文件名称.txt, 文件名称, txt",
        "dir.with.dots/, '', '', ''",
        "., ., ., ''",
        ".., .., .., ''",
        "'', '', '', ''"
    })
    void splitsOnlyTheFinalComponent(String path, String name, String base, String extension) {
        assertEquals(name, FilenameUtils.name(path));
        assertEquals(base, FilenameUtils.baseName(path));
        assertEquals(extension, FilenameUtils.extension(path));
        assertTrue(FilenameUtils.hasExtension(path, extension));
    }

    @Test
    void treatsWindowsAndUnixSeparatorsEquallyOnAnyPlatform() {
        String source = "C:\\dir.v1\\子目录/notes.TXT";
        assertEquals("notes.TXT", FilenameUtils.name(source));
        assertTrue(FilenameUtils.hasExtension(source, ".TXT"));
        assertFalse(FilenameUtils.hasExtension(source, "txt"));
        assertEquals("C:\\dir.v1\\子目录/notes", FilenameUtils.removeExtension(source));
        assertEquals("C:\\dir.v1\\子目录/notes.md", FilenameUtils.changeExtension(source, "md"));
    }

    @Test
    void listsCompoundExtensionsAndSkipsEmptySegments() {
        var extensions = FilenameUtils.extensions("dir.name/archive.tar.gz");
        assertEquals(List.of("tar", "gz"), extensions);
        assertThrows(UnsupportedOperationException.class, extensions::clear);
        assertEquals(List.of("local", "json"), FilenameUtils.extensions(".env..local.json."));
        assertTrue(FilenameUtils.extensions("dir.1/.hidden").isEmpty());
        assertTrue(FilenameUtils.extensions("...").isEmpty());
    }

    @Test
    void changesOnlyTheLastExtension() {
        assertEquals("archive.tar.xz", FilenameUtils.changeExtension("archive.tar.gz", ".xz"));
        assertEquals("archive.tar.gz", FilenameUtils.changeExtension("archive", "tar.gz"));
        assertEquals(".env.bak", FilenameUtils.changeExtension(".env", "bak"));
        assertEquals("a/notes", FilenameUtils.changeExtension("a/notes.txt", ""));
        assertEquals("a/notes.txt", FilenameUtils.changeExtension("a/notes.", "txt"));
    }

    @ParameterizedTest
    @ValueSource(strings = {".", "..", "..txt", "a.", "a..b", "x/y", "x\\y"})
    void rejectsInvalidReplacementExtensions(String extension) {
        assertThrows(IllegalArgumentException.class, () -> FilenameUtils.changeExtension("a.txt", extension));
    }

    @Test
    void requiresAFilenameToChangeTheExtension() {
        for (String path : List.of("", "a/", ".", "..")) {
            assertThrows(IllegalArgumentException.class, () -> FilenameUtils.changeExtension(path, "txt"));
        }
        assertThrows(NullPointerException.class, () -> FilenameUtils.name(null));
        assertThrows(NullPointerException.class, () -> FilenameUtils.changeExtension("a", null));
    }
}

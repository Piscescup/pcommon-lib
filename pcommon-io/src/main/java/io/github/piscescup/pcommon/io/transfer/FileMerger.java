package io.github.piscescup.pcommon.io.transfer;

import io.github.piscescup.pcommon.io.file.AtomicFileWriter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Reassembles ordered file parts without loading their contents into
 * memory. No separators, padding or sorting are applied.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FileMerger {
    private FileMerger() {
    }

    /**
     * Concatenates the supplied parts in list order. Only one part is open
     * at a time. An empty list produces an empty file. The target is replaced
     * atomically after all parts have been read and closed successfully.
     *
     * @param parts  the files to concatenate, typically from {@link FileSplitter#split}
     * @param target the file to create or replace
     * @return the target path
     * @throws IOException if a part cannot be read or the target cannot be written or replaced
     */
    public static Path merge(List<? extends Path> parts, Path target) throws IOException {
        var ordered = List.copyOf(parts);
        return AtomicFileWriter.to(target).write(output -> {
            for (var part : ordered) Files.copy(part, output);
        });
    }
}

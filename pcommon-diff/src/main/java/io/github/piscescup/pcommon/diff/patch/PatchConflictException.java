package io.github.piscescup.pcommon.diff.patch;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Applying a patch with {@link ConflictPolicy#FAIL} detected one or more
 * conflicts. The target remains unchanged.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class PatchConflictException extends IllegalStateException {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final List<PatchConflict<?, ?>> EMPTY = Collections.unmodifiableList(Collections.emptyList());

    private final transient List<PatchConflict<?, ?>> conflicts;

    PatchConflictException(Collection<? extends PatchConflict<?, ?>> conflicts) {
        super(message(conflicts));
        this.conflicts = Collections.unmodifiableList(new ArrayList<>(conflicts));
    }

    private static String message(Collection<? extends PatchConflict<?, ?>> conflicts) {
        var first = conflicts.iterator().next();
        String reason = !first.expectedPresent() ? "key already present"
            : !first.actualPresent() ? "key missing" : "value changed";
        return "Cannot apply patch with " + conflicts.size() + " conflicting "
            + (conflicts.size() == 1 ? "entry" : "entries") + ". First key " + first.identifier() + " (" + reason + ")";
    }

    /**
     * {@return all conflicts in patch order, as an unmodifiable list}
     * The list is empty after deserialization because keys and values may
     * be arbitrary application objects.
     */
    public List<PatchConflict<?, ?>> conflicts() {
        return conflicts == null ? EMPTY : conflicts;
    }
}

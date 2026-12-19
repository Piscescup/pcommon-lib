package io.github.piscescup.pcommon.diff.patch;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Unchecked exception thrown when applying a {@link MapPatch} under
 * {@link ConflictPolicy#FAIL} detects one or more conflicts with the target.
 *
 * <p>All conflicts are validated before any updates are applied, leaving the
 * target unchanged. The exception message summarizes the total conflict count
 * along with the first conflicting key and reason ({@code "key already present"},
 * {@code "key missing"}, or {@code "value changed"}). The full list is
 * available from {@link #conflicts()} in patch check order (creations,
 * modifications, then deletions).
 *
 * <p>Because the underlying conflict list is {@code transient}, deserialized
 * instances preserve the exception message while returning an empty
 * unmodifiable list from {@link #conflicts()}.
 *
 * <pre>{@code
 * try {
 *     updated = patch.applyTo(target);
 * } catch (PatchConflictException e) {
 *     for (PatchConflict<?, ?> conflict : e.conflicts()) {
 *         System.err.println("Conflict on key: " + conflict.identifier());
 *     }
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see ConflictPolicy#FAIL
 * @see PatchConflict
 * @see MapPatch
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

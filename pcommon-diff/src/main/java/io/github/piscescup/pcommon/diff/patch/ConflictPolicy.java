package io.github.piscescup.pcommon.diff.patch;

/**
 * Policy controlling how {@link MapPatch}, {@link SetPatch} and
 * {@link ObjectPatch} handle entries or fields in a target that
 * differ from the recorded starting state.
 *
 * <p>Starting-state checks compare key presence separately from values and use
 * {@link java.util.Objects#equals(Object, Object)} for value equality.
 * {@link #FAIL} is the default policy used by
 * {@link MapPatch#applyTo(java.util.Map)}: it validates every affected key
 * before applying any change and throws {@link PatchConflictException} if any
 * conflict is found. {@link #SKIP} leaves conflicting keys untouched while
 * applying the remaining changes. {@link #OVERWRITE} skips starting-state
 * checks altogether, writing creations and modifications (appending missing
 * modified keys after creations) and removing deleted keys if present.
 *
 * <pre>{@code
 * var patch = MapDiff.between(Map.of("port", 8080), Map.of("port", 9090)).toPatch();
 * Map<String, Integer> updated = patch.applyTo(target, ConflictPolicy.SKIP);
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see MapPatch#applyTo(java.util.Map, ConflictPolicy)
 * @see PatchConflict
 * @see PatchConflictException
 * @since 1.0.0
 */
public enum ConflictPolicy {
    /**
     * Reject the entire patch and report all conflicts. This is the default.
     */
    FAIL,
    /**
     * Leave conflicting keys untouched and apply the other changes.
     */
    SKIP,
    /**
     * Write the new values and remove deleted keys regardless of their current state.
     */
    OVERWRITE
}

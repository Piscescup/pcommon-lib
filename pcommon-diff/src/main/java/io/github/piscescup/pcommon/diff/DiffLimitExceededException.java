package io.github.piscescup.pcommon.diff;

import java.io.Serial;

/**
 * Signals that a {@link ListDiff} could not be completed within the requested
 * distance or time budget. No partial script is returned.
 *
 * <pre>{@code
 * try {
 *     ListDiff.between(previous, current, 100);
 * } catch (DiffLimitExceededException tooLarge) {
 *     // Display a summary instead of a partial edit script.
 * }
 * }</pre>
 *
 * @implNote Both edit-distance and elapsed-time failures use this exception.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DiffLimitExceededException extends IllegalStateException {
    @Serial
    private static final long serialVersionUID = 1L;

    DiffLimitExceededException(String message) {
        super(message);
    }
}

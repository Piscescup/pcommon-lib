package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.function.failable.FailableRunnable;

import java.io.IOException;

/**
 * Flushes or closes both sides of a tee, retaining the first failure.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class TeeSupport {
    private TeeSupport() {
    }

    static void runBoth(FailableRunnable<IOException> primary, FailableRunnable<IOException> branch)
        throws IOException {
        try {
            primary.runOrThrow();
        } catch (IOException | RuntimeException | Error failure) {
            try {
                branch.runOrThrow();
            } catch (IOException | RuntimeException | Error second) {
                // Two wrappers may propagate the same exception from a shared sink.
                if (second != failure) failure.addSuppressed(second);
            }
            throw failure;
        }
        branch.runOrThrow();
    }
}

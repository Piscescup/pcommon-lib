package io.github.piscescup.pcommon.io.transfer;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import static java.util.Objects.requireNonNull;

/**
 * Immutable configuration for a byte-transfer operation.
 *
 * <p>Each transfer allocates its own buffer and byte counters and obtains a
 * fresh {@link MessageDigest} via {@link #newDigest()} when digesting is
 * enabled. Instances may be reused across multiple transfers, provided that the
 * caller-supplied {@code listener} and {@code cancelled} callbacks are
 * thread-safe if used concurrently.
 *
 * <p>All components must be non-null (a {@code null} {@code bufferSize},
 * {@code digestAlgorithm}, or {@code expectedDigest} triggers
 * {@link NullPointerException} when inspected). {@code bufferSize} must be
 * between {@code 1} and {@code Integer.MAX_VALUE - 8} bytes inclusive. If
 * {@code digestAlgorithm} is present, it must name an available JCA algorithm.
 * If {@code expectedDigest} is present, {@code digestAlgorithm} must also be
 * present, and the value must be nonempty valid hexadecimal matching the
 * algorithm's digest length (when nonzero); it is normalized to lower-case
 * hexadecimal.
 *
 * <pre>{@code
 * CopyOptions options = CopyOptions.builder()
 *     .bufferSize(DataSize.ofKibibytes(64))
 *     .maxSize(DataSize.ofMebibytes(10))
 *     .verifySha256(expectedHex)
 *     .onProgress(progress -> System.out.println(progress.transferred()))
 *     .cancelWhen(cancelled::get)
 *     .build();
 * CopyResult result = FileUtils.copy(source, target, options);
 * }</pre>
 *
 * @apiNote When used with
 * {@link io.github.piscescup.pcommon.io.IOUtils#copy(java.io.InputStream, java.io.OutputStream, CopyOptions)},
 * digest verification runs at EOF after bytes have already been written to the
 * destination stream. When used with
 * {@link io.github.piscescup.pcommon.io.FileUtils#copy(java.nio.file.Path, java.nio.file.Path, CopyOptions)},
 * data is staged in a sibling file and moved into place atomically only after
 * verification succeeds.
 *
 * @param bufferSize      the positive maximum transfer chunk size, small enough for one array
 * @param maxSize         the inclusive byte limit
 * @param listener        the callback after each chunk
 * @param cancelled       the cancellation check between chunks
 * @param digestAlgorithm the optional JCA digest algorithm, with a fresh instance per transfer
 * @param expectedDigest  the expected hexadecimal digest, if verification was requested
 * @see CopyProgress
 * @see CopyResult
 * @see ProgressListener
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record CopyOptions(DataSize bufferSize, DataSize maxSize,
                          ProgressListener listener, BooleanSupplier cancelled,
                          Optional<String> digestAlgorithm, Optional<String> expectedDigest) {
    /**
     * Validates the settings before copying.
     *
     * @throws IllegalArgumentException for an invalid size, unavailable algorithm or malformed digest
     */
    public CopyOptions {
        if (bufferSize.toBytes() == 0 || bufferSize.toBytes() > Integer.MAX_VALUE - 8) {
            throw new IllegalArgumentException("Buffer size must fit in a nonempty array");
        }
        requireNonNull(maxSize, "maxSize");
        requireNonNull(listener, "listener");
        requireNonNull(cancelled, "cancelled");
        var digest = digestAlgorithm.map(CopyOptions::createDigest);
        if (expectedDigest.isPresent()) {
            int length = digest.orElseThrow(() ->
                new IllegalArgumentException("Verification requires a digest algorithm")).getDigestLength();
            byte[] bytes = HexFormat.of().parseHex(expectedDigest.orElseThrow());
            if (bytes.length == 0 || length != 0 && bytes.length != length) {
                throw new IllegalArgumentException("Wrong digest length");
            }
            expectedDigest = Optional.of(HexFormat.of().formatHex(bytes));
        }
    }

    /**
     * Creates options without digest calculation.
     *
     * @param bufferSize the positive chunk size
     * @param maxSize    the inclusive byte limit
     * @param listener   the progress callback
     * @param cancelled  the cancellation check
     */
    public CopyOptions(DataSize bufferSize, DataSize maxSize, ProgressListener listener, BooleanSupplier cancelled) {
        this(bufferSize, maxSize, listener, cancelled, Optional.empty(), Optional.empty());
    }

    /**
     * {@return a fresh digest for one transfer, or empty if disabled}
     */
    public Optional<MessageDigest> newDigest() {
        return digestAlgorithm.map(CopyOptions::createDigest);
    }

    private static MessageDigest createDigest(String algorithm) {
        try {
            return MessageDigest.getInstance(algorithm);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalArgumentException("Unavailable digest algorithm: " + algorithm, e);
        }
    }

    /**
     * {@return a builder with an 8 KiB buffer, no callbacks and a limit of {@link Long#MAX_VALUE} bytes}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Mutable builder for {@link CopyOptions} instances.
     *
     * <p>Setter methods validate non-null arguments immediately, while buffer
     * bounds, JCA algorithm availability, and expected digest format are
     * validated when {@link #build()} is called. Modifying the builder leaves
     * previously built instances unchanged. This builder is not thread-safe.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder implements io.github.piscescup.pcommon.contract.Builder<CopyOptions> {
        private DataSize bufferSize = DataSize.ofKibibytes(8);
        private DataSize maxSize = DataSize.ofBytes(Long.MAX_VALUE);
        private ProgressListener listener = _ -> {
        };
        private BooleanSupplier cancelled = () -> false;
        private String algorithm;
        private String expected;

        private Builder() {
        }

        /**
         * Sets the transfer chunk size.
         *
         * @param size the positive buffer size
         * @return this builder
         */
        public Builder bufferSize(DataSize size) {
            bufferSize = requireNonNull(size, "size");
            return this;
        }

        /**
         * Sets an inclusive byte limit.
         *
         * @param size the maximum size
         * @return this builder
         */
        public Builder maxSize(DataSize size) {
            maxSize = requireNonNull(size, "size");
            return this;
        }

        /**
         * Receives progress after each successful chunk.
         *
         * @param listener the callback
         * @return this builder
         */
        public Builder onProgress(ProgressListener listener) {
            this.listener = requireNonNull(listener, "listener");
            return this;
        }

        /**
         * Sets a cooperative cancellation check. It cannot interrupt a blocking read.
         *
         * @param cancelled a function returning true to stop
         * @return this builder
         */
        public Builder cancelWhen(BooleanSupplier cancelled) {
            this.cancelled = requireNonNull(cancelled, "cancelled");
            return this;
        }

        /**
         * Computes a digest of the transferred bytes, replacing any verification setting.
         *
         * @param algorithm the JCA algorithm name, for example {@code SHA-256}
         * @return this builder
         */
        public Builder digest(String algorithm) {
            this.algorithm = requireNonNull(algorithm, "algorithm");
            expected = null;
            return this;
        }

        /**
         * Computes and verifies a SHA-256 digest before reporting success.
         *
         * @param expected the expected digest as 64 hexadecimal digits, ignoring case
         * @return this builder
         */
        public Builder verifySha256(String expected) {
            this.expected = requireNonNull(expected, "expected");
            algorithm = "SHA-256";
            return this;
        }

        /**
         * Captures the current options.
         *
         * @return validated options
         * @throws IllegalArgumentException for an invalid buffer size, algorithm or digest
         */
        @Override
        public CopyOptions build() {
            return new CopyOptions(bufferSize, maxSize, listener, cancelled,
                Optional.ofNullable(algorithm), Optional.ofNullable(expected));
        }
    }
}

package io.github.piscescup.pcommon.io.transfer;

import io.github.piscescup.pcommon.io.IOUtils;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.MessageDigestSpi;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;
import java.security.Security;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@Isolated("Temporarily registers a JCA digest provider in the test JVM")
class UnknownDigestLengthTest {
    private static final String ALGORITHM = "PCommonTest-UnknownLength";

    @Test
    void validatesTheActualDigestWhenTheProviderDoesNotReportItsLength() throws Exception {
        var provider = new Provider("PCommonTestProvider", "1", "Test digest with unknown length") {};
        provider.put("MessageDigest." + ALGORITHM, UnknownLengthSha256.class.getName());
        assertNotEquals(-1, Security.addProvider(provider));
        try {
            byte[] bytes = {0, 1, 2, 3, -1};
            var expected = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            var options = verifying(expected);
            assertEquals(0, options.newDigest().orElseThrow().getDigestLength());
            var result = IOUtils.copy(new ByteArrayInputStream(bytes), OutputStream.nullOutputStream(), options);
            assertEquals(Optional.of(expected), result.digest());
            assertThrows(IllegalArgumentException.class, () -> verifying(""));

            var mismatch = verifying("ff");
            var input = new ByteArrayInputStream(bytes);
            assertThrowsExactly(IOException.class, () -> IOUtils.copy(input, OutputStream.nullOutputStream(), mismatch));
            assertEquals(0, input.available());
        } finally {
            Security.removeProvider(provider.getName());
        }
    }

    private static CopyOptions verifying(String expected) {
        return new CopyOptions(DataSize.ofBytes(2), DataSize.ofBytes(5), _ -> {}, () -> false,
            Optional.of(ALGORITHM), Optional.of(expected));
    }

    /** A non-cloneable digest with MessageDigestSpi's default unknown length. */
    public static final class UnknownLengthSha256 extends MessageDigestSpi {
        private final MessageDigest delegate;

        public UnknownLengthSha256() throws NoSuchAlgorithmException {
            delegate = MessageDigest.getInstance("SHA-256");
        }

        @Override protected void engineUpdate(byte value) { delegate.update(value); }
        @Override protected void engineUpdate(byte[] bytes, int start, int len) { delegate.update(bytes, start, len); }
        @Override protected byte[] engineDigest() { return delegate.digest(); }
        @Override protected void engineReset() { delegate.reset(); }
    }
}

package io.github.piscescup.pcommon.dump.external;

import io.github.piscescup.pcommon.dump.AccountBridge;
import io.github.piscescup.pcommon.dump.DumpIgnore;

class LegacyAccount {
    @DumpIgnore
    String getSecret() {
        return "secret";
    }

    @DumpIgnore
    String getCode() {
        return "code";
    }
}

public class ExternalAccount extends LegacyAccount {
    @Override
    protected String getSecret() {
        return super.getSecret();
    }

    public static final class ReturningView extends AccountBridge {
        // This overrides LegacyAccount.getCode even across AccountBridge.
        @Override
        public String getCode() {
            throw new AssertionError("ignored code");
        }

        public String getLabel() {
            return "visible";
        }
    }
}

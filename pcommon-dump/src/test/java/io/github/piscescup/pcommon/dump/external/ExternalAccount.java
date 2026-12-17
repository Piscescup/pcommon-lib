package io.github.piscescup.pcommon.dump.external;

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
}

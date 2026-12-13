package io.github.piscescup.pcommon.lang.system;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OperatingSystemTest {
    @ParameterizedTest
    @CsvSource({
            "Windows 11, WINDOWS",
            "wINDOWS Server 2022, WINDOWS",
            "Darwin, MACOS",
            "Mac OS X, MACOS",
            "macOS, MACOS",
            "LINUX, LINUX",
            "FreeBSD, BSD",
            "SunOS, SOLARIS",
            "AIX, AIX",
            "unrecognized, UNKNOWN"
    })
    void classifiesSystemNames(String name, OperatingSystem expected) {
        assertEquals(expected, OperatingSystem.fromName(name));
    }

    @Test
    void readsTheCurrentPropertyAndHandlesMissingNames() {
        assertEquals(OperatingSystem.fromName(System.getProperty("os.name")), OperatingSystem.current());
        assertEquals(OperatingSystem.UNKNOWN, OperatingSystem.fromName(null));
    }
}

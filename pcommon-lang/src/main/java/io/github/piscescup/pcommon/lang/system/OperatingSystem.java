package io.github.piscescup.pcommon.lang.system;

import java.util.Locale;

/**
 * Operating system families classified from the JVM's {@code os.name} system
 * property or an explicit name string.
 *
 * <p>{@link #fromName(String)} is null-safe (returning {@link #UNKNOWN} for
 * {@code null}), trims surrounding whitespace via {@link String#strip()},
 * lowercases using {@link Locale#ROOT} for locale independence, and matches
 * common prefixes: {@code "windows"} ({@link #WINDOWS}), {@code "mac os"},
 * {@code "macos"}, or {@code "darwin"} ({@link #MACOS}), {@code "linux"} or
 * {@code "gnu/linux"} ({@link #LINUX}), {@code "freebsd"}, {@code "openbsd"},
 * {@code "netbsd"}, or {@code "dragonfly"} ({@link #BSD}), {@code "sunos"} or
 * {@code "solaris"} ({@link #SOLARIS}), and {@code "aix"} ({@link #AIX}). Any
 * unrecognized name maps to {@link #UNKNOWN}.
 *
 * <p>{@link #current()} queries {@link System#getProperty(String)} for
 * {@code "os.name"} on every call without caching, so subsequent changes to
 * that property are reflected immediately.
 *
 * <pre>{@code
 * OperatingSystem host = OperatingSystem.current();
 * OperatingSystem mac  = OperatingSystem.fromName(" Mac OS X "); // MACOS
 * OperatingSystem none = OperatingSystem.fromName(null);         // UNKNOWN
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum OperatingSystem {
    /**
     * Microsoft Windows.
     */
    WINDOWS,

    /**
     * macOS, including older Mac OS X and Darwin names.
     */
    MACOS,

    /**
     * Linux.
     */
    LINUX,

    /**
     * FreeBSD, OpenBSD, NetBSD or DragonFly BSD.
     */
    BSD,

    /**
     * Solaris or SunOS.
     */
    SOLARIS,

    /**
     * IBM AIX.
     */
    AIX,

    /**
     * Missing or unrecognized operating system name.
     */
    UNKNOWN;

    /**
     * Reads the current JVM's operating system name.
     *
     * @return the corresponding operating system family
     */
    public static OperatingSystem current() {
        return fromName(System.getProperty("os.name"));
    }

    /**
     * Classifies a system name without relying on the JVM's default locale.
     *
     * @param name an operating system name, possibly null
     * @return the corresponding family or {@link #UNKNOWN}
     */
    public static OperatingSystem fromName(String name) {
        if (name == null) return UNKNOWN;
        String normalized = name.strip().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("windows")) return WINDOWS;
        if (normalized.startsWith("mac os") || normalized.startsWith("macos")
            || normalized.startsWith("darwin")) return MACOS;
        if (normalized.startsWith("linux") || normalized.startsWith("gnu/linux")) return LINUX;
        if (normalized.startsWith("freebsd") || normalized.startsWith("openbsd")
            || normalized.startsWith("netbsd") || normalized.startsWith("dragonfly")) return BSD;
        if (normalized.startsWith("sunos") || normalized.startsWith("solaris")) return SOLARIS;
        if (normalized.startsWith("aix")) return AIX;
        return UNKNOWN;
    }
}

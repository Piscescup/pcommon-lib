package io.github.piscescup.pcommon.lang.reflect;

/**
 * Selects how an {@link AccessorRef} looks up and obtains access to members.
 * The policy applies at resolution time. A resolved reader retains the
 * access it obtained.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum AccessPolicy {
    /**
     * Searches public members, including inherited ones, with the normal
     * access checks of this library. This is the default policy.
     */
    PUBLIC,

    /**
     * Searches the target class and then its superclasses for the closest
     * declaration, including non-public members. If none is found, public
     * lookup also considers inherited interface members. The selected member
     * must permit {@link java.lang.reflect.AccessibleObject#trySetAccessible()}.
     * Module boundaries can prevent access.
     */
    DECLARED
}

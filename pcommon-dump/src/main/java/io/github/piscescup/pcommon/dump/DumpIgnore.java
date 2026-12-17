package io.github.piscescup.pcommon.dump;

import java.lang.annotation.*;

/**
 * Omits a property from automatic dump inspection before its value is read.
 * The annotation takes precedence over an explicit inclusion or a
 * {@link DumpName} label. A matching instance field can hide a property
 * even when a public getter supplies the value. Exclusions on conventional
 * public getters apply to matching record components as well. An overridden
 * getter retains exclusions declared by its superclass or an interface,
 * including when an override widens the getter's visibility to public.
 *
 * <pre>{@code
 * public record Account(String name, @DumpIgnore String password) {}
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see DumpName
 * @since 1.0.0
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface DumpIgnore {
}

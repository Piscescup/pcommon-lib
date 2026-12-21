package io.github.piscescup.pcommon.dump;

import java.lang.annotation.*;

/**
 * Supplies the display label for a property in a dump. Inclusion and
 * exclusion filters continue to use the original logical property name.
 * The selected declaration takes precedence over its accessor and backing
 * field. Public overrides can inherit a label from the overridden getter,
 * even if that getter was non-public. Within a getter category a subinterface's
 * label takes precedence over its parent's label. A {@link DumpIgnore} annotation
 * always suppresses the property.
 *
 * <pre>{@code
 * public record Account(@DumpName("Display name") String name) {}
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see DumpIgnore
 * @since 1.0.0
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface DumpName {
    /**
     * Returns the requested label. Blank labels are skipped when resolving
     * the display name, which defaults to the logical property name.
     *
     * @return the display label
     */
    String value();
}

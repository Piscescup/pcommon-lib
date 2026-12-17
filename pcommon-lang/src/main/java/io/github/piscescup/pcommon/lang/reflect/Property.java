package io.github.piscescup.pcommon.lang.reflect;

import io.github.piscescup.pcommon.lang.type.TypeUtils;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Type;

/**
 * A readable instance property with a logical name and a declaration.
 * A property is an {@link Accessor}, so it can be used directly as a
 * function. Its metadata is available even when the value is null.
 *
 * <pre>{@code
 * var name = PropertyUtils.findProperty(User.class, "name").orElseThrow();
 * Object value = name.get(user);
 * var names = users.stream().map(name).toList();
 * }</pre>
 *
 * <p>Properties returned by {@link PropertyUtils} read the current value
 * on each call. They reject null targets and propagate accessor failures
 * as described by {@link AccessorRef}.
 *
 * @param <T> the target type
 * @param <V> the value type, boxed for a primitive declaration
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface Property<T, V> extends Accessor<T, V> {
    /**
     * Returns the logical property name, for example {@code name} for
     * a getter called {@code getName()}.
     *
     * @return the case-sensitive property name
     */
    String name();

    /**
     * Returns the type written on the declaration, including generic
     * arguments. Inherited type variables are left as declared.
     *
     * @return the declared value type, such as {@code List<String>}
     */
    Type genericType();

    /**
     * Returns the erased value type. Primitive declarations retain their
     * primitive class even though {@link #get(Object)} boxes their values.
     *
     * @return the raw class, such as {@code List.class} or {@code int.class}
     */
    default Class<?> rawType() {
        return TypeUtils.getRawType(genericType());
    }

    /**
     * Returns the declaration selected for this property. For a record
     * component this is the component itself, even when its accessor
     * has a custom implementation.
     *
     * @return the {@link java.lang.reflect.RecordComponent},
     * {@link java.lang.reflect.Method} or {@link java.lang.reflect.Field}
     * whose annotations and signature describe this property
     */
    AnnotatedElement source();
}

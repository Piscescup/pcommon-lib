package io.github.piscescup.pcommon.lang.reflect;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.Predicate;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Discovers readable instance properties without invoking getters or reading
 * fields. Only public members accessible to this library are eligible,
 * including inherited members. Discovery defaults to {@link AccessPolicy#PUBLIC}
 * and skips inaccessible declarations.
 *
 * <p>Matching declarations are listed below in decreasing order of precedence.
 * <ol>
 *     <li>A record component, read through its accessor.</li>
 *     <li>A zero-argument {@code isXxx()} returning primitive {@code boolean}.</li>
 *     <li>A zero-argument {@code getXxx()} returning a value.</li>
 *     <li>A public instance field, preferring the nearest declaration.</li>
 * </ol>
 * <p>For the same getter inherited from multiple interfaces, the most
 * specific return type wins. An unresolved tie is reported as ambiguous.
 *
 * <p>Getter names preserve initial acronyms, so {@code getURL()} yields
 * {@code URL} and {@code getName()} yields {@code name}. A lowercase letter
 * immediately after the prefix does not start a property. Static and synthetic
 * members, {@code Object.getClass()} and ordinary methods such as {@code format()}
 * are excluded. For a compiler bridge that exposes an inherited public getter,
 * the original getter supplies the property metadata.
 *
 * <pre>{@code
 * var properties = PropertyUtils.getReadableProperties(User.class);
 * for (var property : properties) {
 *     System.out.println(property.name() + " = " + property.get(user));
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class PropertyUtils {
    private PropertyUtils() {
    }

    /**
     * Lists each readable name once. Record components appear in declaration
     * order, followed by the remaining properties in natural name order.
     * The returned readers can be reused for different instances.
     *
     * @param type the class or interface to inspect
     * @param <T>  the target type
     * @return an immutable list of properties, possibly empty
     * @throws NullPointerException     if {@code type} is null
     * @throws IllegalArgumentException if equally preferred declarations
     *                                  have no unique most specific candidate
     */
    public static <T> List<Property<T, ?>> getReadableProperties(Class<T> type) {
        return getReadableProperties(type, AccessPolicy.PUBLIC);
    }

    /**
     * Lists properties with explicit access checks. {@link AccessPolicy#DECLARED}
     * requests access to public members of otherwise inaccessible types, such as
     * local records, when the declaring module permits it. The same public
     * member selection rules apply under both policies.
     *
     * @param type   the class or interface to inspect
     * @param policy the access policy for linking the selected readers
     * @param <T>    the target type
     * @return an immutable list in the order of {@link #getReadableProperties(Class)}
     * @throws NullPointerException     if either argument is null
     * @throws IllegalArgumentException if a property name is ambiguous
     */
    public static <T> List<Property<T, ?>> getReadableProperties(Class<T> type, AccessPolicy policy) {
        return discover(type, name -> true, requireNonNull(policy, "policy"));
    }

    /**
     * Looks up one exact logical name using the same rules as
     * {@link #getReadableProperties(Class)}. Other names are not resolved.
     *
     * @param type the class or interface to inspect
     * @param name the case-sensitive property name, for example {@code "age"}
     * @param <T>  the target type
     * @return the readable property, or an empty result if none matches
     * @throws NullPointerException     if either argument is null
     * @throws IllegalArgumentException if the requested name is ambiguous
     */
    public static <T> Optional<Property<T, ?>> findProperty(Class<T> type, String name) {
        requireNonNull(name, "name");
        return discover(type, name::equals, AccessPolicy.PUBLIC).stream().findFirst();
    }

    private static <T> List<Property<T, ?>> discover(Class<T> type, Predicate<String> include,
                                                     AccessPolicy policy) {
        requireNonNull(type, "type");
        var result = new ArrayList<Property<T, ?>>();
        var componentMethods = new HashSet<String>();
        var readableComponents = new HashSet<String>();
        if (type.isRecord()) {
            for (var component : type.getRecordComponents()) {
                String name = component.getName();
                componentMethods.add(name);
                if (include.test(name) && add(result, type, name, component, policy)) readableComponents.add(name);
            }
        }

        var candidates = new TreeMap<String, List<Property<T, ?>>>();
        for (var method : type.getMethods()) {
            // A component called isActive or getId already has its own logical name.
            if (componentMethods.contains(method.getName())) continue;
            if (method.isBridge()) {
                method = inheritedGetter(method);
                if (method == null) continue;
            }
            String name = getterName(method);
            if (name != null && !readableComponents.contains(name) && include.test(name)) {
                add(candidates.computeIfAbsent(name, key -> new ArrayList<>()), type, name, method, policy);
            }
        }
        for (var field : type.getFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) continue;
            String name = field.getName();
            if (include.test(name)) {
                add(candidates.computeIfAbsent(name, key -> new ArrayList<>()), type, name, field, policy);
            }
        }
        candidates.forEach((name, readable) -> {
            if (!readable.isEmpty()) result.add(select(type, name, readable));
        });
        return List.copyOf(result);
    }

    private static Method inheritedGetter(Method bridge) {
        if (bridge.getParameterCount() != 0) return null;
        var declaring = bridge.getDeclaringClass();
        var parent = declaring.getSuperclass();
        if (parent == null) return null;
        try {
            // A covariant override has a more specific real method in this class.
            // A visibility bridge only forwards to the inherited declaration.
            if (!declaring.getDeclaredMethod(bridge.getName()).equals(bridge)) return null;
            Method inherited = parent.getMethod(bridge.getName());
            return inherited.getReturnType() == bridge.getReturnType() ? inherited : null;
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private static String getterName(Method method) {
        if (Modifier.isStatic(method.getModifiers()) || method.isBridge() || method.isSynthetic()
            || method.getDeclaringClass() == Object.class || method.getParameterCount() != 0
            || method.getReturnType() == void.class) return null;

        String name = method.getName();
        int prefix;
        if (name.startsWith("get")) prefix = 3;
        else if (name.startsWith("is") && method.getReturnType() == boolean.class) prefix = 2;
        else return null;
        if (name.length() == prefix) return null;

        int first = name.codePointAt(prefix);
        if (Character.isLowerCase(first)) return null;
        int next = prefix + Character.charCount(first);
        if (next < name.length() && Character.isUpperCase(name.codePointAt(next))) {
            return name.substring(prefix);
        }
        return Character.toString(Character.toLowerCase(first)) + name.substring(next);
    }

    private static <T> Property<T, ?> select(Class<T> type, String name, List<Property<T, ?>> candidates) {
        if (candidates.size() == 1) return candidates.getFirst();
        int best = candidates.stream().mapToInt(PropertyUtils::priority).max().orElseThrow();
        candidates.removeIf(property -> priority(property) < best);
        for (var candidate : candidates) {
            if (candidates.stream().allMatch(other -> moreSpecific(candidate.source(), other.source()))) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("Ambiguous property " + type.getTypeName() + "#" + name
            + " declared by " + candidates.stream().map(Property::source).toList());
    }

    private static int priority(Property<?, ?> property) {
        if (property.source() instanceof Field) return 0;
        return ((Method) property.source()).getName().startsWith("is") ? 2 : 1;
    }

    private static boolean moreSpecific(AnnotatedElement candidate, AnnotatedElement other) {
        if (candidate == other) return true;
        if (candidate instanceof Field field) {
            return ((Field) other).getDeclaringClass().isAssignableFrom(field.getDeclaringClass());
        }
        // Unrelated interfaces may declare the same getter with covariant return types.
        Method a = (Method) candidate;
        Method b = (Method) other;
        return a.getName().equals(b.getName()) && a.getReturnType() != b.getReturnType()
            && b.getReturnType().isAssignableFrom(a.getReturnType());
    }

    private static <T> boolean add(List<Property<T, ?>> result, Class<T> type, String name,
                                   AnnotatedElement source, AccessPolicy policy) {
        Member member = source instanceof RecordComponent component ? component.getAccessor() : (Member) source;
        try {
            var reader = AccessorResolver.instance(type, member, policy);
            result.add(new ReadableProperty<>(name, source, reader));
            return true;
        } catch (IllegalAccessException ignored) {
            // Public members of inaccessible types and caller-sensitive getters are not readable here.
            return false;
        }
    }

    private record ReadableProperty<T, V>(String name, AnnotatedElement source, Accessor<T, V> reader)
        implements Property<T, V> {
        @Override
        public Type genericType() {
            if (source instanceof RecordComponent component) return component.getGenericType();
            if (source instanceof Method method) return method.getGenericReturnType();
            return ((Field) source).getGenericType();
        }

        @Override
        public V get(T target) {
            return reader.get(target);
        }
    }
}

package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.lang.reflect.AccessPolicy;
import io.github.piscescup.pcommon.lang.reflect.Accessor;
import io.github.piscescup.pcommon.lang.reflect.FieldUtils;
import io.github.piscescup.pcommon.lang.reflect.PropertyUtils;

import java.lang.reflect.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Resolves property filters and display metadata without reading a target.
 * The resulting readers can be shared by all instances of a type in one dump.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class DumpProperties {
    private DumpProperties() {
    }

    /**
     * A property selected for inspection.
     *
     * @param name     the logical name used for selection
     * @param label    the displayed property or column name
     * @param typeName the declared property type
     * @param accessor the reader bound to the inspected runtime class
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record Reader(String name, String label, String typeName, Accessor<Object, ?> accessor) {
    }

    /**
     * Selects readers in inclusion order, or in discovery order for an
     * empty inclusion list. Exclusions and ignore annotations always win.
     *
     * @param type     the runtime class
     * @param includes the requested logical names
     * @param excludes the excluded logical names
     * @param <T>      the target type
     * @return immutable readers for the selected properties
     */
    static <T> List<Reader> select(Class<T> type, List<String> includes, Set<String> excludes) {
        var properties = PropertyUtils.getReadableProperties(type, AccessPolicy.DECLARED);
        var fields = FieldUtils.getInstanceFields(type).stream().collect(Collectors.groupingBy(Field::getName));
        var methods = new HashMap<String, List<Method>>();
        var components = new HashSet<String>();
        if (type.isRecord()) {
            for (var component : type.getRecordComponents()) components.add(component.getName());
        }
        var hierarchy = new LinkedHashSet<Class<?>>();
        collectTypes(type, hierarchy);
        for (var current : hierarchy.reversed()) collectMethods(current, components, methods);

        var requested = Set.copyOf(includes);
        var readers = new LinkedHashMap<String, Reader>();
        for (var property : properties) {
            String name = property.name();
            if (excludes.contains(name) || (!requested.isEmpty() && !requested.contains(name))) continue;

            var sources = new ArrayList<AnnotatedElement>();
            sources.add(property.source());
            if (property.source() instanceof RecordComponent component) {
                sources.add(component.getAccessor());
            }
            var getters = methods.get(name);
            if (getters != null) {
                // Preserve declaration priority for labels, but consider every exclusion.
                getters.sort(Comparator.comparingInt(method -> getterRank(method, name)));
                sources.addAll(getters);
            }
            sources.addAll(fields.getOrDefault(name, List.of()));
            if (sources.stream().anyMatch(source -> source.isAnnotationPresent(DumpIgnore.class))) continue;
            String label = sources.stream().map(source -> source.getAnnotation(DumpName.class))
                .filter(Objects::nonNull).map(DumpName::value).filter(s -> !s.isBlank()).findFirst().orElse(name);
            readers.put(name, new Reader(name, label, typeName(property.genericType()), property.compose(type::cast)));
        }
        if (includes.isEmpty()) return List.copyOf(readers.values());
        return includes.stream().distinct().map(readers::get).filter(Objects::nonNull).toList();
    }

    // Reverse postorder puts every subtype before its ancestors, even when
    // an interface is reachable through several branches of the hierarchy.
    private static void collectTypes(Class<?> type, Set<Class<?>> hierarchy) {
        if (type == null || hierarchy.contains(type)) return;
        var interfaces = type.getInterfaces();
        for (int i = interfaces.length - 1; i >= 0; i--) collectTypes(interfaces[i], hierarchy);
        collectTypes(type.getSuperclass(), hierarchy);
        hierarchy.add(type);
    }

    // Keep unannotated overrides too, so we can follow a getter widened
    // from package access to protected and finally public.
    private static void collectMethods(Class<?> type, Set<String> components, Map<String, List<Method>> methods) {
        for (var method : type.getDeclaredMethods()) {
            int modifiers = method.getModifiers();
            if (Modifier.isPrivate(modifiers) || Modifier.isStatic(modifiers) || method.isSynthetic() || method.isBridge()
                || method.getParameterCount() != 0 || method.getReturnType() == void.class) continue;
            String name = propertyName(method, components);
            if (name == null) continue;
            var getters = methods.computeIfAbsent(name, key -> new ArrayList<>());
            if (Modifier.isPublic(modifiers) || getters.stream().anyMatch(child -> overrides(child, method))) {
                getters.add(method);
            }
        }
    }

    // All candidates are zero-argument instance methods. Competing isX and
    // getX getters share a property name but cannot override each other.
    private static boolean overrides(Method child, Method parent) {
        var subclass = child.getDeclaringClass();
        var superclass = parent.getDeclaringClass();
        if (!child.getName().equals(parent.getName()) || !superclass.isAssignableFrom(subclass)) return false;
        return Modifier.isProtected(parent.getModifiers())
            || (subclass.getClassLoader() == superclass.getClassLoader()
                && subclass.getPackageName().equals(superclass.getPackageName()));
    }

    // PropertyUtils selects one source. Also match annotations on the getters it supersedes.
    private static String propertyName(Method method, Set<String> components) {
        String name = method.getName();
        if (components.contains(name)) return name;
        int prefix;
        if (name.startsWith("get")) prefix = 3;
        else if (name.startsWith("is") && method.getReturnType() == boolean.class) prefix = 2;
        else return null;
        if (name.length() == prefix) return null;
        int first = name.codePointAt(prefix);
        if (Character.isLowerCase(first)) return null;
        int next = prefix + Character.charCount(first);
        if (next < name.length() && Character.isUpperCase(name.codePointAt(next))) return name.substring(prefix);
        return Character.toString(Character.toLowerCase(first)) + name.substring(next);
    }

    private static int getterRank(Method method, String name) {
        if (method.getName().equals(name)) return 0;
        return method.getName().startsWith("is") ? 1 : 2;
    }

    static String typeName(Type type) {
        if (type instanceof Class<?> cls) {
            if (cls.isArray()) return typeName(cls.componentType()) + "[]";
            String name = cls.getSimpleName();
            return name.isEmpty() ? cls.getTypeName() : name;
        }
        if (type instanceof ParameterizedType generic) {
            return typeName(generic.getRawType()) + Arrays.stream(generic.getActualTypeArguments())
                .map(DumpProperties::typeName).collect(Collectors.joining(", ", "<", ">"));
        }
        if (type instanceof GenericArrayType array) return typeName(array.getGenericComponentType()) + "[]";
        if (type instanceof WildcardType wildcard) {
            if (wildcard.getLowerBounds().length > 0) return "? super " + typeName(wildcard.getLowerBounds()[0]);
            Type upper = wildcard.getUpperBounds()[0];
            return upper == Object.class ? "?" : "? extends " + typeName(upper);
        }
        return type.getTypeName();
    }
}

package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.dump.DumpNode.*;

import java.lang.reflect.Array;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * One synchronous inspection. The active path detects cycles independently
 * of the per-input caches used to replay shared objects and one-shot sources.
 * All references to live inputs are discarded with the session.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class DumpSession {
    // Restrict size probes to known storage classes. Even a JDK wrapper can
    // delegate size() to a source that consumes its only iterator.
    private static final Set<Class<?>> SIZED = Set.copyOf(List.of(
        ArrayList.class, LinkedList.class, ArrayDeque.class, HashSet.class, LinkedHashSet.class,
        HashMap.class, LinkedHashMap.class, IdentityHashMap.class, TreeMap.class, EnumMap.class,
        ConcurrentHashMap.class, CopyOnWriteArrayList.class, CopyOnWriteArraySet.class, PriorityQueue.class,
        Arrays.asList(1).getClass(),
        Collections.emptyList().getClass(), Collections.emptySet().getClass(), Collections.emptyMap().getClass(),
        Collections.singletonList(1).getClass(), Collections.singleton(1).getClass(),
        Collections.singletonMap(1, 1).getClass(),
        List.of().getClass(), List.of(1).getClass(), Set.of().getClass(), Set.of(1).getClass(),
        Map.of().getClass(), Map.of(1, 1).getClass()));

    private final DumpOptions options;
    private final Map<Selection, List<DumpProperties.Reader>> schemas = new HashMap<>();
    private final IdentityHashMap<Object, String> ancestors = new IdentityHashMap<>();
    private final IdentityHashMap<Object, Map<String, Object>> reads = new IdentityHashMap<>();
    private final IdentityHashMap<Object, Prefix> prefixes = new IdentityHashMap<>();
    private int remaining;

    /**
     * Starts an inspection with its own node budget and identity caches.
     *
     * @param options the settings fixed for this inspection
     */
    DumpSession(DumpOptions options) {
        this.options = options;
        remaining = options.maxNodes();
    }

    /**
     * Captures the root of this session at path {@code $}.
     *
     * @param value the root value, possibly null
     * @return the snapshot for rendering after this session is discarded
     */
    DumpNode capture(Object value) {
        return inspect(value, 0, "$");
    }

    private DumpNode inspect(Object value, int depth, String path) {
        remaining--;
        if (value == null) return new ValueNode("null", "null", false);
        if (value instanceof ErrorNode failure) return failure;
        Prefix prefix = null;
        try {
            String name = displayType(value);
            var scalar = ValueFormatter.format(value, name, options);
            if (scalar != null) return scalar;

            String ancestor = ancestors.get(value);
            if (ancestor != null) return new ReferenceNode(name, ancestor);
            if (value instanceof Map<?, ?> || isSequence(value)) {
                prefix = prefixes.computeIfAbsent(value, Prefix::new);
                if (prefix.failure != null) return prefix.failure;
            }
            if (depth > options.maxDepth()) {
                var size = prefix == null ? OptionalInt.empty() : prefix.size;
                return new ValueNode(name, size.isPresent() ? "(" + size.getAsInt() + ")" : "<" + name + ">", false);
            }

            ancestors.put(value, path);
            try {
                if (prefix != null) {
                    return value instanceof Map<?, ?> ? map(prefix, name, depth, path) : sequence(prefix, name, depth, path);
                }
                return switch (value) {
                    case Optional<?> o -> optional(o.orElse(null), name, depth, path);
                    case OptionalInt o -> optional(o.isPresent() ? o.getAsInt() : null, name, depth, path);
                    case OptionalLong o -> optional(o.isPresent() ? o.getAsLong() : null, name, depth, path);
                    case OptionalDouble o -> optional(o.isPresent() ? o.getAsDouble() : null, name, depth, path);
                    default -> object(value, name, depth, path);
                };
            } finally {
                ancestors.remove(value);
            }
        } catch (RuntimeException failure) {
            var node = error(failure);
            if (prefix != null) prefix.failure = node;
            return node;
        }
    }

    // Inspect the payload normally. Optional.toString() could expose ignored fields.
    private DumpNode optional(Object value, String type, int depth, String path) {
        if (value == null) return new ValueNode(type, "<empty>", false);
        if (remaining == 0) return new ValueNode(type, "<node limit>", false);
        var child = inspect(value, depth + 1, path + ".value");
        if (child instanceof ValueNode scalar) return new ValueNode(type, scalar.text(), scalar.numeric());
        return new ObjectNode(type, List.of(new PropertyNode("value", child.typeName(), child)));
    }

    private static String displayType(Object value) {
        return switch (value) {
            case Enum<?> constant -> constant.getDeclaringClass().getSimpleName();
            case Map<?, ?> _ -> "Map";
            case List<?> _ -> "List";
            case Set<?> _ -> "Set";
            case Collection<?> _ -> "Collection";
            case Iterable<?> _ when !(value instanceof Path) -> "Iterable";
            case Iterator<?> _ -> "Iterator";
            default -> {
                String name = value.getClass().getSimpleName();
                yield name.isEmpty() ? value.getClass().getTypeName() : name;
            }
        };
    }

    private record Selection(Class<?> type, boolean filtered) {
    }

    private ObjectNode object(Object target, String type, int depth, String path) {
        var selection = new Selection(target.getClass(), depth == 0 && !options.includes().isEmpty());
        var readers = schemas.computeIfAbsent(selection, key -> DumpProperties.select(key.type(),
            key.filtered() ? options.includes() : List.of(), options.excludes()));
        var properties = new ArrayList<PropertyNode>();
        var cache = reads.computeIfAbsent(target, ignored -> new HashMap<>());
        for (var reader : readers) {
            if (remaining == 0) {
                properties.add(new PropertyNode("…", "", new ValueNode("", "<node limit>", false)));
                break;
            }
            String name = reader.name();
            // Null is a valid result and must also be cached.
            if (!cache.containsKey(name)) {
                try {
                    cache.put(name, reader.accessor().get(target));
                } catch (RuntimeException failure) {
                    cache.put(name, error(failure));
                }
            }
            var child = inspect(cache.get(name), depth + 1, path + "." + name);
            properties.add(new PropertyNode(reader.label(), reader.typeName(), child));
        }
        return new ObjectNode(type, properties);
    }

    private static boolean isSequence(Object value) {
        return value instanceof Iterable<?> || value instanceof Iterator<?> || value.getClass().isArray();
    }

    private CollectionNode sequence(Prefix prefix, String type, int depth, String path) {
        var elements = new ArrayList<DumpNode>();
        while (remaining > 0 && elements.size() < options.limit() && prefix.has(elements.size())) {
            int index = elements.size();
            Object row = prefix.items.get(index);
            // Object rows share their table's depth. Another container adds a level.
            boolean nested = row != null && (isSequence(row) || row instanceof Map<?, ?>);
            elements.add(inspect(row, nested ? depth + 1 : depth, path + "[" + index + "]"));
        }
        return new CollectionNode(type, elements, prefix.size, prefix.truncated(elements.size()));
    }

    private MapNode map(Prefix prefix, String type, int depth, String path) {
        var entries = new ArrayList<EntryNode>();
        while (remaining >= 2 && entries.size() < options.limit() && prefix.has(entries.size())) {
            int index = entries.size();
            var entry = (Map.Entry<?, ?>) prefix.items.get(index);
            String entryPath = path + "[" + index + "]";
            remaining--; // Reserve the value before expanding a structured key.
            var key = inspect(entry.getKey(), depth + 1, entryPath + ".key");
            remaining++;
            var item = inspect(entry.getValue(), depth + 1, entryPath + ".value");
            entries.add(new EntryNode(key, item));
        }
        return new MapNode(type, entries, prefix.size, prefix.truncated(entries.size()));
    }

    private static ErrorNode error(RuntimeException failure) {
        // Reflective accessors wrap checked exceptions in IllegalStateException.
        Throwable cause = failure;
        if (failure instanceof IllegalStateException && failure.getCause() instanceof Exception checked
            && !(checked instanceof RuntimeException)) {
            if (checked instanceof InterruptedException) {
                Thread.currentThread().interrupt();
                throw failure;
            }
            cause = checked;
        }
        // Throwable.getMessage() can itself execute user code or expose private data.
        Class<?> type = cause.getClass();
        if (type.isAnonymousClass()) type = type.getSuperclass();
        return new ErrorNode(type.getSimpleName());
    }

    private static OptionalInt sizeOf(Object source) {
        if (source.getClass().isArray()) return OptionalInt.of(Array.getLength(source));
        if (source instanceof EnumSet<?> set) return OptionalInt.of(set.size());
        if (source.getClass() == TreeSet.class) {
            // Range views also have class TreeSet, but their size() may traverse every entry.
            long size = ((TreeSet<?>) source).spliterator().getExactSizeIfKnown();
            return size < 0 ? OptionalInt.empty() : OptionalInt.of((int) size);
        }
        if (!SIZED.contains(source.getClass())) return OptionalInt.empty();
        return OptionalInt.of(source instanceof Map<?, ?> map ? map.size() : ((Collection<?>) source).size());
    }

    /**
     * Incrementally buffers only requested entries. Repeated references can
     * replay this prefix at different depths without requesting a new iterator.
     * A failed read invalidates the entire prefix for all subsequent references.
     */
    private static final class Prefix {
        private final Object source;
        private final List<Object> items = new ArrayList<>();
        private OptionalInt size;
        private Iterator<?> iterator;
        private ErrorNode failure;

        Prefix(Object source) {
            this.source = source;
            size = sizeOf(source);
        }

        boolean has(int index) {
            if (index < items.size()) return true;
            if (size.isPresent() && index >= size.getAsInt()) return false;
            if (source.getClass().isArray()) {
                items.add(Array.get(source, index));
                return true;
            }
            if (iterator == null) {
                iterator = switch (source) {
                    case Map<?, ?> map -> map.entrySet().iterator();
                    case Iterable<?> sequence -> sequence.iterator();
                    default -> (Iterator<?>) source;
                };
            }
            if (!iterator.hasNext()) {
                size = OptionalInt.of(index);
                return false;
            }
            Object next = iterator.next();
            if (source instanceof Map<?, ?>) {
                // Some iterators reuse a single mutable entry for every row.
                next = new AbstractMap.SimpleImmutableEntry<>((Map.Entry<?, ?>) next);
            }
            items.add(next);
            return true;
        }

        boolean truncated(int count) {
            return size.isEmpty() || size.getAsInt() > count;
        }
    }
}

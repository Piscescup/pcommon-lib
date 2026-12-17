package io.github.piscescup.pcommon.dump;

import java.util.*;
import java.util.function.Function;

/**
 * Inspection settings captured at the start of a build. Formatter order is
 * significant when multiple registered supertypes match the same value.
 *
 * @param limit           the maximum number of rows per container
 * @param maxDepth        the deepest level expanded below the root
 * @param maxNodes        the total number of values that may be inspected
 * @param maxStringLength the maximum number of graphemes per formatted value
 * @param includes        ordered root property names, empty to select all
 * @param excludes        property names to skip at every depth
 * @param formatters      custom scalar formatters in registration order
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
record DumpOptions(int limit, int maxDepth, int maxNodes, int maxStringLength,
                   List<String> includes, Set<String> excludes,
                   Map<Class<?>, Function<Object, String>> formatters) {
    /**
     * Copies the selection and formatting rules before invoking any user code.
     *
     * @param limit           the row limit
     * @param maxDepth        the depth limit
     * @param maxNodes        the inspection budget
     * @param maxStringLength the scalar text limit
     * @param includes        the root selection
     * @param excludes        the recursive exclusions
     * @param formatters      the registered formatters
     */
    DumpOptions {
        includes = List.copyOf(includes);
        excludes = Set.copyOf(excludes);
        formatters = Collections.unmodifiableMap(new LinkedHashMap<>(formatters));
    }
}

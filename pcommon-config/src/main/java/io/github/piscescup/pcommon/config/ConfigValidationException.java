package io.github.piscescup.pcommon.config;

import java.io.Serial;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Reports every missing or invalid definition in one validation pass.
 * The message includes key names only. Structured failures retain their
 * original causes, which can contain input values.
 *
 * <pre>{@code
 * try {
 *     config.validateAll(List.of(host, port));
 * } catch (ConfigValidationException failure) {
 *     failure.problems().forEach(problem -> System.out.println(problem.key()));
 * }
 * }</pre>
 *
 * @implNote The problem list is transient because converters may throw
 * exceptions containing arbitrary application state.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ConfigValidationException extends IllegalArgumentException {
    @Serial
    private static final long serialVersionUID = 1L;

    private final transient List<ConfigResolution<?>> problems;

    ConfigValidationException(List<ConfigResolution<?>> problems) {
        super("Configuration problems for " +
            problems.stream().map(ConfigResolution::key).collect(Collectors.joining(", ")));
        this.problems = List.copyOf(problems);
    }

    /**
     * Returns missing and failed resolutions in definition order, retaining
     * separate occurrences of repeated keys.
     *
     * @return an unmodifiable list, empty after Java deserialization
     */
    public List<ConfigResolution<?>> problems() {
        return problems == null ? List.of() : problems;
    }
}

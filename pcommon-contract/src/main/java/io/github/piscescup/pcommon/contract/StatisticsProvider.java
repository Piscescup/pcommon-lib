package io.github.piscescup.pcommon.contract;

/**
 * Supplies a domain-specific summary of a source.
 *
 * <p>This is a {@link FunctionalInterface} whose functional method is
 * {@link #statistics()}. The implementation defines the population being summarized
 * and whether each invocation samples live data or a previously captured state.
 * Use {@link RuntimeException} as {@code E} for sources without checked failures.
 *
 * <pre>{@code
 * StatisticsProvider<Integer, RuntimeException> count = () -> items.size();
 * int total = count.statistics();
 * }</pre>
 *
 * @apiNote This interface imposes no contract on snapshot isolation, caching,
 * nullability of the returned summary, or thread safety; implementations should
 * specify whether repeated calls recompute the summary or return a stable view.
 * @implSpec Implementations that encounter checked failures while collecting
 * statistics declare the appropriate exception type as {@code E}.
 * @param <S> the statistics result type
 * @param <E> the exception that collecting statistics may throw
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface StatisticsProvider<S, E extends Exception> {
    /**
     * Computes the statistics for this source.
     *
     * @return a summary of the source
     * @throws E if collecting the statistics fails
     */
    S statistics() throws E;
}

package io.github.piscescup.pcommon.contract;

/**
 * Supplies a domain-specific summary. The implementation defines the
 * population and whether each call samples live data or a captured state.
 * Use {@link RuntimeException} for sources without checked failures.
 *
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

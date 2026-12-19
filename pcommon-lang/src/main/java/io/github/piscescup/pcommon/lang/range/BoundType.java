package io.github.piscescup.pcommon.lang.range;

/**
 * Specifies whether a finite endpoint of a {@link Range} is included in or
 * excluded from the interval.
 *
 * <p>In standard interval notation, {@link #CLOSED} corresponds to a square
 * bracket ({@code [} or {@code ]}) and {@link #OPEN} corresponds to a
 * parenthesis ({@code (} or {@code )}). Unbounded sides of a {@link Range}
 * have no bound type.
 *
 * <pre>{@code
 * Range<Integer> halfOpen = Range.of(0, BoundType.CLOSED, 10, BoundType.OPEN);
 * BoundType lower = halfOpen.getLowerBoundType(); // BoundType.CLOSED
 * BoundType upper = halfOpen.getUpperBoundType(); // BoundType.OPEN
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Range#of(Comparable, BoundType, Comparable, BoundType)
 * @see Range#getLowerBoundType()
 * @see Range#getUpperBoundType()
 * @since 1.0.0
 */
public enum BoundType {
    /**
     * The endpoint is excluded.
     */
    OPEN,
    /**
     * The endpoint is included.
     */
    CLOSED
}

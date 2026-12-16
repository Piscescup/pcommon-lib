package io.github.piscescup.pcommon.lang.entry;

import java.io.Serializable;
import java.util.List;

/**
 * The {@code Entry} interface defines a contract for an entry that can hold multiple elements.
 * It provides methods to get the number of elements in the entry and to convert the entry into a List.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface Entry extends Serializable {

    /**
     * Returns the number of elements of this entry.
     *
     * @return the number of elements.
     */
    int arity();

    /**
     * Lists the components in declaration order, preserving null components.
     *
     * @return an unmodifiable list of the components
     */
    List<?> toList();
}

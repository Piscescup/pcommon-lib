package io.github.piscescup.pcommon.util.entries;

import java.io.Serial;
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
     * Converts the current entry into a list containing its elements.
     *
     * @return a List containing the elements of this entry.
     */
    List<?> toList();
}

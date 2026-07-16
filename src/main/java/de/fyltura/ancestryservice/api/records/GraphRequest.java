package de.fyltura.ancestryservice.api.records;

import jakarta.validation.constraints.NotNull;

/**
 * Body of POST /api/graphs: {@code {"pairs": [[10, 3], [2, 3], ...]}}.
 *
 * <p>Only presence is validated here. What counts as a valid graph is decided once.
 *
 * @param pairs the (parent, child) pairs, each entry exactly two ids
 */
public record GraphRequest(@NotNull(message = "pairs required") int[][] pairs) {
}
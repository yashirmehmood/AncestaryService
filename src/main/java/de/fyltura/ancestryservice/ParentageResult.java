package de.fyltura.ancestryservice;

import java.util.Set;

/**
 * Result of Task 1.
 *
 * @param zeroParent individuals in the graph with no known parent
 * @param oneParent   individuals in the graph with exactly one known parent
 */
public record ParentageResult(Set<Integer> zeroParent, Set<Integer> oneParent) {

    /**
     * this constructor; keeps the record immutable by defensively copying the given sets.
     */
    public ParentageResult {
        zeroParent = Set.copyOf(zeroParent);
        oneParent = Set.copyOf(oneParent);
    }
}

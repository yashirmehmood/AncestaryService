package de.fyltura.ancestryservice;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Stateless analyzer for (parent, child) relationship in the given graph.
 *
 * <p>Task 1: given a list of (parent, child) pairs, return the individuals with zero known
 * parents and the individuals with exactly one known parent.
 *
 * <p>Instances are immutable.
 */
public final class AncestryAnalyzer {

    /** Max Upper bound Limit defined by the task specification.*/
    public static final int MAX_PAIRS = 1_000_000;

    public ParentageResult analyze(int[][] parentChildPairs) {

        Objects.requireNonNull(parentChildPairs, "parentChildPairs not supposed to be null");

        if (parentChildPairs.length > MAX_PAIRS) {
            throw new IllegalArgumentException(
                    "input exceeds the supported limit of " + MAX_PAIRS + " pairs");
        }

        Map<Integer, Integer> countParents = HashMap.newHashMap(parentChildPairs.length * 2);

        for (int[] pair : parentChildPairs) {
            if (pair == null || pair.length != 2) {
                throw new IllegalArgumentException("each pair must contain exactly {parent, child}");
            }
            int parent = pair[0];
            int child = pair[1];
            if (parent == child) {
                throw new IllegalArgumentException("individual " + parent + " cannot be its own parent");
            }

            countParents.putIfAbsent(parent, 0);
            countParents.merge(child, 1, Integer::sum);
        }

        Set<Integer> zeroParent = new HashSet<>();
        Set<Integer> oneParent = new HashSet<>();

        for (Map.Entry<Integer, Integer> entry : countParents.entrySet()) {
            switch (entry.getValue()) {
                case 0 -> zeroParent.add(entry.getKey());
                case 1 -> oneParent.add(entry.getKey());
                default -> {}
            }
        }
        return new ParentageResult(zeroParent, oneParent);
    }
}
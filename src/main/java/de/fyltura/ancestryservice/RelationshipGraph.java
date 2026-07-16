package de.fyltura.ancestryservice;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * An immutable child to parents index over a (parent, child) pair list.
 *
 * <p>Task 1 deliberately does not build this, because counting parents needs no edges. Task 2
 * has to walk upwards, so it does. The index is built once and then queried any number of times.
 *
 */
public final class RelationshipGraph {

    private static final int[] NO_PARENTS = new int[0];

    /**
     * All individual in the graph act like a key. Individuals that only ever appear as a parent map
     * to an empty array, which is what makes {@link #contains(int)} answer for them too.
     */
    private final Map<Integer, int[]> parentsByChild;

    private final int pairCount;

    private RelationshipGraph(Map<Integer, int[]> parentsByChild, int pairCount) {
        this.parentsByChild = parentsByChild;
        this.pairCount = pairCount;
    }

    public static RelationshipGraph of(int[][] parentChildPairs) {
        InputValidation.requireValidGraph(parentChildPairs);

        Map<Integer, int[]> parents = HashMap.newHashMap(parentChildPairs.length * 2);

        for (int[] pair : parentChildPairs) {
            InputValidation.requireValidPair(pair);
            int parent = pair[0];
            int child = pair[1];

            parents.putIfAbsent(parent, NO_PARENTS);

            parents.compute(child, (id, known) -> {
                if (known == null || known.length == 0) {
                    return new int[] {parent};
                }
                int[] grown = Arrays.copyOf(known, known.length + 1);
                grown[known.length] = parent;
                return grown;
            });
        }
        return new RelationshipGraph(parents, parentChildPairs.length);
    }

    int[] parentsOf(int individual) {
        return parentsByChild.getOrDefault(individual, NO_PARENTS);
    }

    public Set<Integer> individualIds() {return parentsByChild.keySet();}

    public boolean contains(int individual) {
        return parentsByChild.containsKey(individual);
    }

    public Set<Integer> individuals() {
        return Set.copyOf(parentsByChild.keySet());
    }

    public int individualCount() {
        return parentsByChild.size();
    }

    public int pairCount() {
        return pairCount;
    }
}
package de.fyltura.ancestryservice;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Stateless analyzer for (parent, child) relationship in the given graph.
 *
 * <p>Task 1: given a list of (parent, child) pairs, return the individuals with zero known
 * parents and the individuals with exactly one known parent.
 *
 * <p>Task 2: given two individuals, report whether they share at least one known ancestor.
 *
 * <p>Instances are immutable.
 */
public final class AncestryAnalyzer {

    /** Max Upper bound Limit defined by the task specification.*/
    public static final int MAX_PAIRS = 1_000_000;

    /**
     * Find the parents of the individuals of the graph.
     *
     * <p>Time complexity: O(n) for n pairs, one pass to count and one pass over the distinct
     *
     * @param graph pairs of {parentId, childId}
     * @return the individuals with zero and with exactly one known parent
     * @throws IllegalArgumentException if a pair is malformed
     */

    public ParentageResult analyze(RelationshipGraph graph) {
        Objects.requireNonNull(graph, "graph not supposed to be null");

        Set<Integer> zeroParent = new HashSet<>();
        Set<Integer> oneParent = new HashSet<>();

        for (int individual : graph.individualIds()) {
            switch (graph.parentsOf(individual).length) {
                case 0 -> zeroParent.add(individual);
                case 1 -> oneParent.add(individual);
                default -> {}
            }
        }
        return new ParentageResult(zeroParent, oneParent);
    }

    /**
     * Whether two individuals share at least one known ancestor.
     *
     * <p>Direct lineage counts. The specification annotates {@code [6, 5] => true} with "as they
     * are in direct line aka one is ancestor of the other one", so an individual that is an
     * ancestor of the other is treated as a hit even when there is no third common ancestor
     * above them. Both individuals are therefore compared including themselves, not only their
     * strict ancestors.
     *
     * <p>Two individuals that are the same node return true, on the same reading.
     *
     * @param graph  the indexed graph, see {@link RelationshipGraph#of(int[][])}
     * @param first  an individual present in the graph
     * @param second an individual present in the graph
     * @throws NullPointerException     if the graph is null
     * @throws IllegalArgumentException if either individual is not in the graph
     */
    public boolean shareCommonAncestor(RelationshipGraph graph, int first, int second) {
        Objects.requireNonNull(graph, "graph not supposed to be null");
        requireKnown(graph, first);
        requireKnown(graph, second);

        Set<Integer> levelOneLine = lineageOf(graph, first);
        Set<Integer> visited = new HashSet<>();
        Deque<Integer> pending = new ArrayDeque<>();
        visited.add(second);
        pending.add(second);

        while (!pending.isEmpty()) {
            int current = pending.poll();
            if (levelOneLine.contains(current)) {
                return true;
            }
            for (int parent : graph.parentsOf(current)) {
                if (visited.add(parent)) {
                    pending.add(parent);
                }
            }
        }
        return false;
    }

    /**
     * {@link #shareCommonAncestor(RelationshipGraph, int, int)} with a stored graph instead, as
     * this rebuilds the index on every call.
     */
    public boolean shareCommonAncestor(int[][] parentChildPairs, int first, int second) {
        return shareCommonAncestor(RelationshipGraph.of(parentChildPairs), first, second);
    }

    /** The individual plus all of its ancestors. */
    private Set<Integer> lineageOf(RelationshipGraph graph, int individual) {
        Set<Integer> lineage = new HashSet<>();
        Deque<Integer> pending = new ArrayDeque<>();
        lineage.add(individual);
        pending.add(individual);

        while (!pending.isEmpty()) {
            int current = pending.poll();
            for (int parent : graph.parentsOf(current)) {
                if (lineage.add(parent)) {
                    pending.add(parent);
                }
            }
        }
        return lineage;
    }

    private void requireKnown(RelationshipGraph graph, int individual) {
        if (!graph.contains(individual)) {
            throw new IllegalArgumentException("individual " + individual + " is not in the graph");
        }
    }
}
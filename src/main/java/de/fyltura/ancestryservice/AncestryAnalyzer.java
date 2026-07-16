package de.fyltura.ancestryservice;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;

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
     * Task 1: the individuals with zero known parents and those with exactly one.
     *
     * <p>No index is built. Counting parents never asks who they are, so a child to parents map
     * would store every edge this method does not need. Task 2 does traverse and does build one
     *
     * @param parentChildPairs pairs of {parentId, childId}; must not be {@code null} and must not
     *                         contain {@code null} or malformed entries
     * @return the individuals with zero and with exactly one known parent
     * @throws NullPointerException     if the pair list is null
     * @throws IllegalArgumentException if a pair is malformed or the list exceeds {@link #MAX_PAIRS}
     */
    public ParentageResult analyze(int[][] parentChildPairs) {
        InputValidation.requireValidGraph(parentChildPairs);

        Map<Integer, Integer> countParents = HashMap.newHashMap(parentChildPairs.length * 2);

        for (int[] pair : parentChildPairs) {
            InputValidation.requireValidPair(pair);
            int parent = pair[0];
            int child = pair[1];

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

    /**
     * {@link #analyze(int[][])} over an already built index. A stored graph has one because Task 2
     * needs one, so this saves it from keeping the raw pair list alive purely to feed the other
     * overload. The index records the same parents that {@link #analyze(int[][])} counts, so the
     * two agree by construction rather than by coincidence.
     *
     * <p>Validation happened in {@link RelationshipGraph#of(int[][])}. An index cannot hold a
     * malformed pair, so there is nothing left here to reject.
     *
     * <p>Time complexity: O(v) for v individuals, against O(n) for n pairs.
     *
     * @param graph the indexed graph, see {@link RelationshipGraph#of(int[][])}
     * @return the individuals with zero and with exactly one known parent
     * @throws NullPointerException if the graph is null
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
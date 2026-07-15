package de.fyltura.ancestryservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CommonAncestorTest {

    private final AncestryAnalyzer analyzer = new AncestryAnalyzer();

    private static final int[][] SAMPLE_GRAPH = {
            {10, 3}, {2, 3}, {3, 6}, {5, 6}, {5, 17}, {4, 5}, {4, 8}, {8, 9}
    };

    private final RelationshipGraph graph = RelationshipGraph.of(SAMPLE_GRAPH);

    @Test
    @DisplayName("the four examples from the specification")
    void specificationExamples() {
        assertFalse(analyzer.shareCommonAncestor(graph, 3, 8));
        assertTrue(analyzer.shareCommonAncestor(graph, 5, 8));
        assertTrue(analyzer.shareCommonAncestor(graph, 6, 8));
        assertTrue(analyzer.shareCommonAncestor(graph, 6, 5));
    }

    @Test
    @DisplayName("direct lineage counts even when there is no third common ancestor")
    void directLineageWithoutCommonAncestor() {
        // The spec's [6, 5] example is also true via ancestor 4, so it does not pin the reading
        // down. This graph does: 1 is the parent of 2 and there is nothing above either of them.
        RelationshipGraph twoNodes = RelationshipGraph.of(new int[][] {{1, 2}});

        assertTrue(analyzer.shareCommonAncestor(twoNodes, 1, 2));
        assertTrue(analyzer.shareCommonAncestor(twoNodes, 2, 1));
    }

    @Test
    @DisplayName("unrelated roots share nothing")
    void unrelatedRoots() {
        assertFalse(analyzer.shareCommonAncestor(graph, 10, 4));
    }

    @Test
    @DisplayName("two parents of the same child are not themselves related")
    void coParentsAreNotRelated() {
        // 10 and 2 are both parents of 3, but nothing sits above either of them.
        assertFalse(analyzer.shareCommonAncestor(graph, 10, 2));
    }

    @Test
    @DisplayName("siblings share their parent")
    void siblings() {
        assertTrue(analyzer.shareCommonAncestor(graph, 6, 17));
    }

    @Test
    @DisplayName("distant cousins share a far ancestor")
    void distantRelatives() {
        // 9's line is 8 then 4; 17's line is 5 then 4.
        assertTrue(analyzer.shareCommonAncestor(graph, 9, 17));
    }

    @Test
    @DisplayName("an individual shares a line with itself")
    void sameIndividual() {
        assertTrue(analyzer.shareCommonAncestor(graph, 9, 9));
        assertTrue(analyzer.shareCommonAncestor(graph, 10, 10));
    }

    @Test
    @DisplayName("individuals in disconnected components share nothing")
    void disconnectedComponents() {
        RelationshipGraph split = RelationshipGraph.of(new int[][] {{1, 2}, {3, 4}});

        assertFalse(analyzer.shareCommonAncestor(split, 2, 4));
    }

    @Test
    @DisplayName("the answer does not depend on argument order")
    void symmetry() {
        for (int first : graph.individuals()) {
            for (int second : graph.individuals()) {
                assertEquals(
                        analyzer.shareCommonAncestor(graph, first, second),
                        analyzer.shareCommonAncestor(graph, second, first),
                        "asymmetric for " + first + ", " + second);
            }
        }
    }

    @Test
    @DisplayName("an individual outside the graph is rejected")
    void unknownIndividual() {
        assertThrows(IllegalArgumentException.class, () -> analyzer.shareCommonAncestor(graph, 999, 3));
        assertThrows(IllegalArgumentException.class, () -> analyzer.shareCommonAncestor(graph, 3, 999));
    }

    @Test
    @DisplayName("the raw pair overload agrees with the indexed one")
    void rawPairOverload() {
        assertTrue(analyzer.shareCommonAncestor(SAMPLE_GRAPH, 6, 8));
        assertFalse(analyzer.shareCommonAncestor(SAMPLE_GRAPH, 3, 8));
    }

    @Test
    @DisplayName("the graph rejects the same invalid input as Task 1")
    void invalidInput() {
        assertThrows(NullPointerException.class, () -> RelationshipGraph.of(null));
        assertThrows(IllegalArgumentException.class, () -> RelationshipGraph.of(new int[][] {{1}}));
        assertThrows(IllegalArgumentException.class, () -> RelationshipGraph.of(new int[][] {null}));
        assertThrows(IllegalArgumentException.class, () -> RelationshipGraph.of(new int[][] {{1, 1}}));
    }

    @Test
    @DisplayName("the graph indexes both parents and children as individuals")
    void graphContainsEveryone() {
        assertEquals(9, graph.individualCount());
        assertTrue(graph.contains(10));
        assertTrue(graph.contains(9));
        assertFalse(graph.contains(999));
    }
}
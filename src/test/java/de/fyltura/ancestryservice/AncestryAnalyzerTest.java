package de.fyltura.ancestryservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AncestryAnalyzerTest {

    private final AncestryAnalyzer analyzer = new AncestryAnalyzer();

    private static final int[][] SAMPLE_GRAPH = {
            {10, 3}, {2, 3}, {3, 6}, {5, 6}, {5, 17}, {4, 5}, {4, 8}, {8, 9}
    };

    @Test
    @DisplayName("sample graph from the specification")
    void sampleGraph() {
        ParentageResult result = analyzer.analyze(SAMPLE_GRAPH);

        assertEquals(Set.of(10, 2, 4), result.zeroParent());
        assertEquals(Set.of(5, 17, 8, 9), result.oneParent());
    }

    @Test
    @DisplayName("empty input yields empty collections")
    void emptyInput() {
        ParentageResult result = analyzer.analyze(new int[0][]);

        assertTrue(result.zeroParent().isEmpty());
        assertTrue(result.oneParent().isEmpty());
    }

    @Test
    @DisplayName("disconnected components are handled independently")
    void disconnectedGraph() {
        int[][] pairs = {{1, 2}, {3, 4}, {5, 4}, {100, 200}};

        ParentageResult result = analyzer.analyze(pairs);

        assertEquals(Set.of(1, 3, 5, 100), result.zeroParent());
        assertEquals(Set.of(2, 200), result.oneParent());
    }

    @Test
    @DisplayName("nodes with two parents appear in neither collection")
    void twoParentsExcluded() {
        int[][] pairs = {{1, 3}, {2, 3}};

        ParentageResult result = analyzer.analyze(pairs);

        assertEquals(Set.of(1, 2), result.zeroParent());
        assertTrue(result.oneParent().isEmpty());
    }

    @Test
    @DisplayName("identifiers may be negative, sparse and non contiguous")
    void nonContiguousIds() {
        int[][] pairs = {{-5, 900_000}, {Integer.MAX_VALUE, 900_000}, {900_000, 7}};

        ParentageResult result = analyzer.analyze(pairs);

        assertEquals(Set.of(-5, Integer.MAX_VALUE), result.zeroParent());
        assertEquals(Set.of(7), result.oneParent());
    }

    @Test
    @DisplayName("deep chain over many generations")
    void deepChain() {
        int generations = 100_000;
        int[][] pairs = new int[generations][2];
        for (int i = 0; i < generations; i++) {
            pairs[i] = new int[] {i, i + 1};
        }

        ParentageResult result = analyzer.analyze(pairs);

        assertEquals(Set.of(0), result.zeroParent());
        assertEquals(generations, result.oneParent().size());
    }

    @Test
    @DisplayName("one million pairs are processed within the limit")
    void maximumSizedInput() {
        int pairCount = AncestryAnalyzer.MAX_PAIRS;
        int[][] pairs = new int[pairCount][2];
        for (int i = 0; i < pairCount; i++) {
            pairs[i] = new int[] {i, i + 1};
        }

        ParentageResult result = analyzer.analyze(pairs);

        assertEquals(Set.of(0), result.zeroParent());
        assertEquals(pairCount, result.oneParent().size());
    }

    @Test
    @DisplayName("the returned collections are immutable")
    void resultIsImmutable() {
        ParentageResult result = analyzer.analyze(SAMPLE_GRAPH);

        assertThrows(UnsupportedOperationException.class, () -> result.zeroParent().add(42));
        assertThrows(UnsupportedOperationException.class, () -> result.oneParent().add(42));
    }

    @Test
    @DisplayName("invalid input is rejected")
    void invalidInput() {
        assertThrows(NullPointerException.class, () -> analyzer.analyze((int[][]) null));
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(new int[][] {{1}}));
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(new int[][] {null}));
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(new int[][] {{1, 1}}));
        assertThrows(NullPointerException.class, () -> analyzer.analyze((RelationshipGraph) null));
    }
}
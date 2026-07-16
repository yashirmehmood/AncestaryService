package de.fyltura.ancestryservice.api;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.fyltura.ancestryservice.AncestryAnalyzer;
import de.fyltura.ancestryservice.ParentageResult;
import de.fyltura.ancestryservice.RelationshipGraph;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GraphContainerTest {

    private static final int[][] SAMPLE_GRAPH = {
            {10, 3}, {2, 3}, {3, 6}, {5, 6}, {5, 17}, {4, 5}, {4, 8}, {8, 9}
    };

    private GraphContainer storedSampleGraph() {
        return new GraphContainer("id", RelationshipGraph.of(SAMPLE_GRAPH), new AncestryAnalyzer());
    }

    @Test
    @DisplayName("the Task 1 result is computed once and then reused")
    void parentageIsMemoized() {
        GraphContainer container = storedSampleGraph();

        // Identity, not equality. Two equal results would mean the work was done twice.
        assertSame(container.parentage(), container.parentage());
    }

    @Test
    @DisplayName("concurrent first callers share one computation")
    void parentageIsComputedOnceUnderContention() throws Exception {
        GraphContainer container = storedSampleGraph();
        int threads = 32;
        CountDownLatch startTogether = new CountDownLatch(1);
        List<Future<ParentageResult>> results = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    startTogether.await();
                    return container.parentage();
                }));
            }
            startTogether.countDown();
        }

        ParentageResult first = results.getFirst().get();
        for (Future<ParentageResult> result : results) {
            assertSame(first, result.get(), "the result was computed more than once");
        }
    }

    @Test
    @DisplayName("Task 2 reads the stored graph and needs no lock to do it")
    void commonAncestorIsAnsweredConcurrently() throws Exception {
        GraphContainer container = storedSampleGraph();
        List<Future<Boolean>> results = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(16)) {
            for (int i = 0; i < 64; i++) {
                results.add(pool.submit(() -> container.shareCommonAncestor(6, 8)));
            }
        }
        for (Future<Boolean> result : results) {
            assertTrue(result.get());
        }
    }

    @Test
    @DisplayName("an individual outside the graph is rejected, not answered")
    void unknownIndividual() {
        GraphContainer container = storedSampleGraph();

        assertThrows(IllegalArgumentException.class, () -> container.shareCommonAncestor(999, 8));
    }
}
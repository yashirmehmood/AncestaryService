package de.fyltura.ancestryservice.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.fyltura.ancestryservice.AncestryAnalyzer;
import de.fyltura.ancestryservice.RelationshipGraph;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import de.fyltura.ancestryservice.api.exceptions.GraphNotFoundException;
import de.fyltura.ancestryservice.api.exceptions.StoreCapacityExceededException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GraphStoreTest {

    private static final int[][] SAMPLE_GRAPH = {{1, 2}, {2, 3}};

    private GraphStore storeWithCapacity(int capacity) {
        return new GraphStore(new AncestryAnalyzer(), capacity);
    }

    private RelationshipGraph sampleGraph() {
        return RelationshipGraph.of(SAMPLE_GRAPH);
    }

    @Test
    @DisplayName("a stored graph comes back under the id it was given")
    void storeAndGet() {
        GraphStore store = storeWithCapacity(10);

        GraphContainer container = store.store(sampleGraph());

        assertSame(container, store.get(container.id()));
    }

    @Test
    @DisplayName("an unknown id is rejected rather than answered with null")
    void unknownId() {
        GraphStore store = storeWithCapacity(10);

        assertThrows(GraphNotFoundException.class, () -> store.get("nope"));
        assertThrows(GraphNotFoundException.class, () -> store.discard("nope"));
    }

    @Test
    @DisplayName("discarding frees the id and the slot")
    void discard() {
        GraphStore store = storeWithCapacity(1);
        GraphContainer container = store.store(sampleGraph());

        assertThrows(StoreCapacityExceededException.class, () -> store.store(sampleGraph()));

        store.discard(container.id());

        assertEquals(0, store.size());
        store.store(sampleGraph());
    }

    @Test
    @DisplayName("concurrent submissions get distinct ids and none are lost")
    void concurrentSubmissions() throws Exception {
        GraphStore store = storeWithCapacity(200);
        int submissions = 200;
        Set<String> ids = ConcurrentHashMap.newKeySet();
        CountDownLatch startTogether = new CountDownLatch(1);

        try (ExecutorService pool = Executors.newFixedThreadPool(16)) {
            for (int i = 0; i < submissions; i++) {
                pool.submit(() -> {
                    startTogether.await();
                    ids.add(store.store(sampleGraph()).id());
                    return null;
                });
            }
            startTogether.countDown();
        }

        assertEquals(submissions, ids.size());
        assertEquals(submissions, store.size());
        ids.forEach(store::get);
    }

    @Test
    @DisplayName("capacity holds even when everyone submits at once")
    void capacityIsNotRacy() throws Exception {
        int capacity = 10;
        GraphStore store = storeWithCapacity(capacity);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger refused = new AtomicInteger();
        CountDownLatch startTogether = new CountDownLatch(1);

        try (ExecutorService pool = Executors.newFixedThreadPool(32)) {
            for (int i = 0; i < 100; i++) {
                pool.submit(() -> {
                    startTogether.await();
                    try {
                        store.store(sampleGraph());
                        accepted.incrementAndGet();
                    } catch (StoreCapacityExceededException expected) {
                        refused.incrementAndGet();
                    }
                    return null;
                });
            }
            startTogether.countDown();
        }

        // A size() check before put would let more than capacity through here.
        assertEquals(capacity, accepted.get());
        assertEquals(100 - capacity, refused.get());
        assertEquals(capacity, store.size());
    }
}
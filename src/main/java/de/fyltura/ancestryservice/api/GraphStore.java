package de.fyltura.ancestryservice.api;

import de.fyltura.ancestryservice.AncestryAnalyzer;
import de.fyltura.ancestryservice.RelationshipGraph;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import de.fyltura.ancestryservice.api.exceptions.GraphNotFoundException;
import de.fyltura.ancestryservice.api.exceptions.StoreCapacityExceededException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class GraphStore {

    private final Map<String, GraphContainer> graphs = new ConcurrentHashMap<>();

    private final AtomicInteger reserved = new AtomicInteger();

    private final AncestryAnalyzer analyzer;
    private final int capacity;

    GraphStore(AncestryAnalyzer analyzer, @Value("${ancestry.store.capacity}") int capacity) {
        this.analyzer = analyzer;
        this.capacity = capacity;
    }

    public GraphContainer store(RelationshipGraph graph) {
        if (reserved.incrementAndGet() > capacity) {
            reserved.decrementAndGet();
            throw new StoreCapacityExceededException(capacity);
        }
        GraphContainer container = new GraphContainer(UUID.randomUUID().toString(), graph, analyzer);
        graphs.put(container.id(), container);
        return container;
    }

    public GraphContainer get(String id) {
        GraphContainer container = graphs.get(id);
        if (container == null) {
            throw new GraphNotFoundException(id);
        }
        return container;
    }

    public void discard(String id) {
        if (graphs.remove(id) == null) {
            throw new GraphNotFoundException(id);
        }
        reserved.decrementAndGet();
    }

    public int size() {
        return graphs.size();
    }
}
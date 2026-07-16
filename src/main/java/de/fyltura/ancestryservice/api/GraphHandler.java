package de.fyltura.ancestryservice.api;

import de.fyltura.ancestryservice.ParentageResult;
import de.fyltura.ancestryservice.RelationshipGraph;
import de.fyltura.ancestryservice.api.records.CommonAncestorResponse;
import de.fyltura.ancestryservice.api.records.GraphRequest;
import de.fyltura.ancestryservice.api.records.GraphSummary;
import de.fyltura.ancestryservice.api.records.ParentageResponse;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The graph is the resource. Submitting it and asking about it are separate requests, which is
 * what the spec asks for when it says the results shall be available on a second request.
 *
 * <p>Both questions are GETs on the stored graph, so they are safe, idempotent and cacheable,
 * and a caller can ask either of them any number of times without resubmitting the data.
 *
 * <p>No orchestration lives here. The controller translates HTTP into a call on
 * {@link GraphContainer} and back, and every error is raised by the layer that found it and mapped
 * once in {@link ApiExceptionManager}.
 */

@RestController
@RequestMapping("/api/graphs")
class GraphHandler {

    private final GraphStore store;

    GraphHandler(GraphStore store) {
        this.store = store;
    }

    /** Accepts a graph, stores it, indexes it, and returns the ID that may be used to make inquiries about it. */
    @PostMapping
    ResponseEntity<GraphSummary> submit(@Valid @RequestBody GraphRequest request) {
        GraphContainer stored = store.store(RelationshipGraph.of(request.pairs()));

        return ResponseEntity.created(URI.create("/api/graphs/" + stored.id()))
                .body(GraphSummary.of(stored));
    }

    @GetMapping("/{id}")
    GraphSummary describe(@PathVariable String id) {
        return GraphSummary.of(store.get(id));
    }

    /** Task 1: endpoint for the individuals which have zero or one known parent */
    @GetMapping("/{id}/parentage")
    ParentageResponse parentage(@PathVariable String id) {
        ParentageResult result = store.get(id).parentage();

        return new ParentageResponse(result.zeroParent(), result.oneParent());
    }

    /** Task 2: endpoint for those individuals which share at least one known ancestor. */
    @GetMapping("/{id}/common-ancestor")
    CommonAncestorResponse commonAncestor(
            @PathVariable String id, @RequestParam int first, @RequestParam int second) {

        return new CommonAncestorResponse(first, second, store.get(id).shareCommonAncestor(first, second));
    }

    /** Makes the graph available. A caller requires a means to return a slot because the store is limited. */
    @DeleteMapping("/{id}")
    ResponseEntity<Void> discard(@PathVariable String id) {
        store.discard(id);

        return ResponseEntity.noContent().build();
    }
}
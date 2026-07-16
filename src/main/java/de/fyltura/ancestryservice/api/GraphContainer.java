package de.fyltura.ancestryservice.api;

import de.fyltura.ancestryservice.AncestryAnalyzer;
import de.fyltura.ancestryservice.ParentageResult;
import de.fyltura.ancestryservice.RelationshipGraph;
import java.time.Instant;

/**
 * One submitted graph, plus the results derived from it.
 *
 * <p>The index is built once when the graph is submitted, not per request. Task 1 and Task 2 both
 * read it and neither writes to it, so an arbitrary number of concurrent requests can share one
 * instance without a lock. {@link RelationshipGraph} being immutable is what buys that.
 *
 * <p>The Task 1 result is not computed on submission. The spec asks for the result on a second
 * request, and a 1,000,000 pair POST should not pay for work that may never be requested. It is
 * computed on the first ask and kept, so the second ask is a field read.
 *
 * <p>Task 2 cannot be precomputed the same way. The pair is user input at query time, and there
 * are O(v^2) of them.
 */
public final class GraphContainer {

    private final String id;
    private final Instant submittedAt;
    private final RelationshipGraph graph;
    private final AncestryAnalyzer analyzer;


    private volatile ParentageResult parentage;

    GraphContainer(String id, RelationshipGraph graph, AncestryAnalyzer analyzer) {
        this.id = id;
        this.graph = graph;
        this.analyzer = analyzer;
        this.submittedAt = Instant.now();
    }

    public ParentageResult parentage() {
        ParentageResult local = parentage;
        if (local == null) {
            synchronized (this) {
                local = parentage;
                if (local == null) {
                    local = analyzer.analyze(graph);
                    parentage = local;
                }
            }
        }
        return local;
    }

    public boolean shareCommonAncestor(int first, int second) {
        return analyzer.shareCommonAncestor(graph, first, second);
    }

    public String id() {
        return id;
    }

    public Instant submittedAt() {
        return submittedAt;
    }

    public int individualCount() {
        return graph.individualCount();
    }

    public int pairCount() {
        return graph.pairCount();
    }
}
package de.fyltura.ancestryservice.api;

import de.fyltura.ancestryservice.AncestryAnalyzer;
import de.fyltura.ancestryservice.ParentageResult;
import de.fyltura.ancestryservice.RelationshipGraph;
import java.time.Instant;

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
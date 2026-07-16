package de.fyltura.ancestryservice.api.records;

import de.fyltura.ancestryservice.api.GraphContainer;

import java.time.Instant;

public record GraphSummary(String id, int pairCount, int individualCount, Instant submittedAt) {

    public static GraphSummary of(GraphContainer stored) {
        return new GraphSummary(
                stored.id(), stored.pairCount(), stored.individualCount(), stored.submittedAt());
    }
}
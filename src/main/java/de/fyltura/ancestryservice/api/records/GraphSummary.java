package de.fyltura.ancestryservice.api.records;

import de.fyltura.ancestryservice.api.GraphContainer;

import java.time.Instant;

/**
 * What the caller gets back for a stored graph. The counts are a cheap receipt: they let the
 * caller confirm the service read the graph it meant to send before asking anything about it.
 */
public record GraphSummary(String id, int pairCount, int individualCount, Instant submittedAt) {

    public static GraphSummary of(GraphContainer stored) {
        return new GraphSummary(
                stored.id(), stored.pairCount(), stored.individualCount(), stored.submittedAt());
    }
}
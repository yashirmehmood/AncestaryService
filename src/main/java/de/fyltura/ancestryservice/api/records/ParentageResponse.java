package de.fyltura.ancestryservice.api.records;

import java.util.Set;

/**
 * Task 1 over the wire. Field names follow {@link de.fyltura.ancestryservice.ParentageResult} so
 * the JSON and the record do not have to be read side by side.
 *
 * <p>Order within each collection is not defined, per the spec.
 */
public record ParentageResponse(Set<Integer> zeroParent, Set<Integer> oneParent) {
}
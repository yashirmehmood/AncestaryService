package de.fyltura.ancestryservice.api.records;

import java.util.Set;

public record ParentageResponse(Set<Integer> zeroParent, Set<Integer> oneParent) {
}
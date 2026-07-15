package de.fyltura.ancestryservice;

import java.util.Set;

public record ParentageResult(Set<Integer> zeroParent, Set<Integer> oneParent) {
    public ParentageResult {
        zeroParent = Set.copyOf(zeroParent);
        oneParent = Set.copyOf(oneParent);
    }
}

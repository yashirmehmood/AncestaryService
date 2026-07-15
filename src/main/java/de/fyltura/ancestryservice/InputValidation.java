package de.fyltura.ancestryservice;

import java.util.Objects;

/**
 * Validation shared by Task 1 and Task 2, so that both reject exactly the same inputs.
 */
final class InputValidation {

    private InputValidation() {
    }

    static void requireValidGraph(int[][] parentChildPairs) {
        Objects.requireNonNull(parentChildPairs, "parentChildPairs not supposed to be null");

        if (parentChildPairs.length > AncestryAnalyzer.MAX_PAIRS) {
            throw new IllegalArgumentException(
                    "input exceeds the supported limit of " + AncestryAnalyzer.MAX_PAIRS + " pairs");
        }
    }

    static void requireValidPair(int[] pair) {
        if (pair == null || pair.length != 2) {
            throw new IllegalArgumentException("each pair must contain exactly {parent, child}");
        }
        if (pair[0] == pair[1]) {
            throw new IllegalArgumentException("individual " + pair[0] + " cannot be its own parent");
        }
    }
}
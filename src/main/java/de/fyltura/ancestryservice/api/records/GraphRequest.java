package de.fyltura.ancestryservice.api.records;

import jakarta.validation.constraints.NotNull;

public record GraphRequest(@NotNull(message = "pairs required") int[][] pairs) {
}
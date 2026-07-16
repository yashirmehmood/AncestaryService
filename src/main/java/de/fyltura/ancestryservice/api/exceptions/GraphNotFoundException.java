package de.fyltura.ancestryservice.api.exceptions;

public class GraphNotFoundException extends RuntimeException {

    public GraphNotFoundException(String id) {
        super("no graph with id " + id);
    }
}
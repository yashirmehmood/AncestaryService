package de.fyltura.ancestryservice.api.exceptions;

/** There is no graph associated with this ID; it has never been uploaded or deleted since. */
public class GraphNotFoundException extends RuntimeException {

    public GraphNotFoundException(String id) {
        super("no graph with id " + id);
    }
}
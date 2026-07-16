package de.fyltura.ancestryservice.api.exceptions;

public class StoreCapacityExceededException extends RuntimeException {

    public StoreCapacityExceededException(int capacity) {
        super("the store holds max of " + capacity + " graphs, discard one before submitting another");
    }
}
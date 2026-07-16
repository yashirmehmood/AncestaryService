package de.fyltura.ancestryservice.api.exceptions;

/** The store is full. This is a 5xx instead of a 4xx because it wasn't the caller's fault.*/
public class StoreCapacityExceededException extends RuntimeException {

    public StoreCapacityExceededException(int capacity) {
        super("the store holds max of " + capacity + " graphs, discard one before submitting another");
    }
}
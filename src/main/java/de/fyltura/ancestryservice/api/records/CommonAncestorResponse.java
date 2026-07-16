package de.fyltura.ancestryservice.api.records;


/**
 * Task 2 over the wire. The pair is echoed back so a response stands on its own in a log.
 */
public record CommonAncestorResponse(int first, int second, boolean shareCommonAncestor) {
}
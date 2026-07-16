package de.fyltura.ancestryservice.api;

import de.fyltura.ancestryservice.api.exceptions.GraphNotFoundException;
import de.fyltura.ancestryservice.api.exceptions.StoreCapacityExceededException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * The one place that turns a domain exception into a status code.
 *
 * <p>The algorithm has no idea it is behind HTTP and should not gain one. It reports a bad
 * argument the way Java reports a bad argument, and the mapping happens here.
 *
 * <p>Responses are RFC 9457 problem details, matching what Spring already emits for an unreadable
 * body or a missing query parameter, so a client parses one error shape.
 */
@RestControllerAdvice
class ApiExceptionManager {

    @ExceptionHandler(GraphNotFoundException.class)
    ProblemDetail notFound(GraphNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Graph not found", exception.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid input", exception.getMessage());
    }

    @ExceptionHandler(StoreCapacityExceededException.class)
    ProblemDetail storeFull(StoreCapacityExceededException exception) {
        return problem(HttpStatus.INSUFFICIENT_STORAGE, "Store full", exception.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
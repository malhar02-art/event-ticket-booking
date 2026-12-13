package com.incubyte.eventbooking.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.TreeMap;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                              HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = ApiProblems.create(status, ((ServletWebRequest) request).getRequest());
        if (ex instanceof MethodArgumentNotValidException invalid) {
            var errors = new TreeMap<String, String>();
            invalid.getFieldErrors().forEach(error ->
                    errors.putIfAbsent(error.getField(), error.isBindingFailure()
                            ? "Invalid value" : error.getDefaultMessage()));
            problem.setProperty("errors", errors);
            problem.setDetail("Correct the invalid fields and try again.");
        } else if (ex instanceof HttpMessageNotReadableException) {
            problem.setDetail("Malformed JSON or invalid field type.");
        } else if (ex instanceof ResponseStatusException business && business.getReason() != null) {
            problem.setDetail(business.getReason());
        }
        return super.handleExceptionInternal(ex, problem, headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail unexpected(Exception exception, HttpServletRequest request) {
        log.error("Unhandled API exception", exception);
        ProblemDetail problem = ApiProblems.create(HttpStatus.INTERNAL_SERVER_ERROR, request);
        problem.setDetail("An unexpected error occurred.");
        return problem;
    }
}

package com.incubyte.eventbooking.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

import java.net.URI;

public final class ApiProblems {
    private ApiProblems() {
    }

    public static ProblemDetail create(HttpStatusCode status, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatus(status);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setDetail(problem.getTitle());
        return problem;
    }
}

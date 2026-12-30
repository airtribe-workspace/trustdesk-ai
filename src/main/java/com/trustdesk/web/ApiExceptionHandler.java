package com.trustdesk.web;

import com.trustdesk.exception.BusinessRuleException;
import com.trustdesk.exception.ResourceNotFoundException;
import com.trustdesk.web.filter.CorrelationIdFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<Object> notFound(ResourceNotFoundException ex) {
        return respond(HttpStatus.NOT_FOUND, HttpHeaders.EMPTY, ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    ResponseEntity<Object> conflict(BusinessRuleException ex) {
        return respond(HttpStatus.CONFLICT, HttpHeaders.EMPTY, ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> unexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, HttpHeaders.EMPTY, "An unexpected error occurred.");
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        String message = body instanceof ProblemDetail problem && problem.getDetail() != null
                ? problem.getDetail() : "Request could not be processed.";
        return respond(status, headers, message);
    }

    private ResponseEntity<Object> respond(HttpStatusCode status, HttpHeaders headers, String message) {
        return ResponseEntity.status(status).headers(headers)
                .body(new ApiError(Instant.now(), status.value(), message, MDC.get(CorrelationIdFilter.MDC_KEY)));
    }
}

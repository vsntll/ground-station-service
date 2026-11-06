package dev.groundstation.api;

import dev.groundstation.api.Dtos.ErrorDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiErrors {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErrorDto> typeMismatch(MethodArgumentTypeMismatchException e) {
        return bad("Parameter '" + e.getName() + "' has invalid value '" + e.getValue() + "'"
                + (e.getName().equals("since") ? "; expected an ISO-8601 instant like 2026-01-01T00:00:00Z" : ""));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ErrorDto> missing(MissingServletRequestParameterException e) {
        return bad("Missing required parameter '" + e.getParameterName() + "'");
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ErrorDto> invalid(HandlerMethodValidationException e) {
        return bad(e.getParameterValidationResults().stream()
                .map(r -> r.getMethodParameter().getParameterName() + " "
                        + r.getResolvableErrors().getFirst().getDefaultMessage())
                .collect(Collectors.joining("; ")));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ErrorDto> status(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(new ErrorDto(e.getStatusCode().value(), e.getReason()));
    }

    private static ResponseEntity<ErrorDto> bad(String message) {
        return ResponseEntity.badRequest().body(new ErrorDto(HttpStatus.BAD_REQUEST.value(), message));
    }
}

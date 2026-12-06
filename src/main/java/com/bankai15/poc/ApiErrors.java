package com.bankai15.poc;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;
@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(RestClientResponseException.class)
    ResponseEntity<?> upstream(RestClientResponseException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("error","Camunda API returned HTTP " + e.getStatusCode().value(), "detail", e.getResponseBodyAsString()));
    }
    @ExceptionHandler(ResourceAccessException.class)
    ResponseEntity<?> unavailable(ResourceAccessException e) {
        return ResponseEntity.status(503).body(Map.of("error","Cannot reach Camunda. Check runtime, port and health."));
    }
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> invalid(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("error",String.valueOf(e.getReason())));
    }
}

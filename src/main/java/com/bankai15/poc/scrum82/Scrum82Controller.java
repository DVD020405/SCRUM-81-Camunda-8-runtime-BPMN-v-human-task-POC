package com.bankai15.poc.scrum82;

import java.sql.SQLException;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.client.RestClientResponseException;

@RestController
@Profile("scrum82")
@RequestMapping("/api/scrum82")
public class Scrum82Controller {
    private final Scrum82CamundaClient camunda;
    private final MockResultRepository db;
    public Scrum82Controller(Scrum82CamundaClient camunda, MockResultRepository db) {
        this.camunda = camunda; this.db = db;
    }
    private String process(String workflow) {
        return switch (workflow) {
            case "integrated" -> "scrum82_human_service_poc";
            case "worker" -> "scrum82_worker_only_poc";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid workflow");
        };
    }
    @GetMapping("/health")
    public Map<String,Object> health() throws SQLException {
        db.check();
        return Map.of("database", "UP", "camunda", camunda.get("/topology"));
    }
    @PostMapping("/deploy/{workflow}")
    public Map<?,?> deploy(@PathVariable String workflow) {
        return camunda.deploy(process(workflow) + ".bpmn");
    }
    @PostMapping("/start/{workflow}")
    public Map<?,?> start(@PathVariable String workflow, @RequestBody Map<String,Object> input) {
        String op, ex;
        try { op = MockResultWorker.id(input.get("operationId")); ex = MockResultWorker.id(input.get("exceptionId")); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid mock ID"); }
        String mode = String.valueOf(input.get("testMode"));
        if (!MockResultWorker.MODES.contains(mode)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid mode");
        return camunda.post("/process-instances", Map.of("processDefinitionId", process(workflow),
            "variables", Map.of("operationId",op,"exceptionId",ex,"testMode",mode)));
    }
    @GetMapping("/results/{operationId}")
    public Map<String,Object> result(@PathVariable String operationId) throws SQLException {
        try { return db.find(MockResultWorker.id(operationId)); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid mock ID"); }
    }
    @GetMapping("/instances/{key}")
    public Map<?,?> instance(@PathVariable String key) {
        if (!key.matches("[0-9]+")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid instance key");
        return camunda.get("/process-instances/{key}", key);
    }
    @ExceptionHandler(RestClientResponseException.class)
    public org.springframework.http.ResponseEntity<Map<String,Object>> upstream(RestClientResponseException e) {
        return org.springframework.http.ResponseEntity.status(e.getStatusCode()).body(Map.of(
            "error", "Camunda API error", "status", e.getStatusCode().value(), "detail", e.getResponseBodyAsString()));
    }
    @ExceptionHandler({SQLException.class, org.springframework.web.client.ResourceAccessException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String,String> unavailable(Exception e) { return Map.of("error", "Check local Camunda/PostgreSQL connection and credentials", "type", e.getClass().getSimpleName()); }
}

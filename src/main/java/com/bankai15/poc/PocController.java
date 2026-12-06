package com.bankai15.poc;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/poc")
public class PocController {
    private final CamundaService service;
    public PocController(CamundaService service) { this.service = service; }
    @GetMapping("/topology") public Map<?,?> topology() { return service.topology(); }
    @PostMapping("/deploy") public Map<?,?> deploy() { return service.deploy(); }
    @PostMapping("/instances") public Map<?,?> start() { return service.start(); }
    @GetMapping("/instances/{key}") public Map<?,?> instance(@PathVariable String key) { return service.instance(key); }
    @GetMapping("/instances/{key}/tasks") public Map<?,?> tasks(@PathVariable String key) { return service.tasks(key); }
    @GetMapping("/instances/{key}/variables") public Map<?,?> variables(@PathVariable String key) { return service.variables(key); }
    @GetMapping("/tasks/{key}") public Map<?,?> task(@PathVariable String key) { return service.task(key); }
    @PostMapping("/tasks/{key}/claim") public Map<?,?> claim(@PathVariable String key) { return service.claim(key); }
    @PostMapping("/tasks/{key}/complete") public Map<?,?> complete(@PathVariable String key) { return service.complete(key); }
}

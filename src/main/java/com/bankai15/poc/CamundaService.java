package com.bankai15.poc;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class CamundaService {
    static final String PROCESS_ID = "s1_st_24_human_task_poc";
    private static final Logger log = LoggerFactory.getLogger(CamundaService.class);
    private final RestClient client;
    private final String username;
    private final String expectedVersion;

    public CamundaService(@Value("${poc.camunda.base-url}") String baseUrl,
                          @Value("${poc.camunda.username}") String username,
                          @Value("${poc.camunda.password}") String password,
                          @Value("${poc.camunda.expected-version}") String expectedVersion) {
        // Local-only demo: no production or remote endpoints.
        URI uri = URI.create(baseUrl);
        if (!"http".equals(uri.getScheme()) || !List.of("localhost", "127.0.0.1").contains(uri.getHost())
                || !"/v2".equals(uri.getPath()) || uri.getUserInfo()!=null || uri.getQuery()!=null || uri.getFragment()!=null) {
            throw new IllegalArgumentException("Use local http://localhost:<port>/v2 only");
        }
        if (username.isBlank()) throw new IllegalArgumentException("Set CAMUNDA_USERNAME");
        if (password.isBlank()) throw new IllegalArgumentException("Set CAMUNDA_PASSWORD in environment");
        var http = java.net.http.HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory)
                .defaultHeaders(h -> h.setBasicAuth(username, password)).build();
        this.username = username;
        this.expectedVersion = expectedVersion;
    }

    public Map<?,?> topology() {
        var result = client.get().uri("/topology").retrieve().body(Map.class);
        var actual = result.get("gatewayVersion");
        log.info("TOPOLOGY actualVersion={} expectedVersion={}", actual, expectedVersion);
        return Map.of("expectedVersion", expectedVersion, "versionMatches", expectedVersion.equals(actual),
                "topology", result, "demoUser", username);
    }
    private void requireVersion() {
        if (!Boolean.TRUE.equals(topology().get("versionMatches")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Runtime version differs from expected pin; confirm with team");
    }
    public Map<?,?> deploy() {
        requireVersion();
        var parts = new LinkedMultiValueMap<String,Object>();
        parts.add("resources", new ClassPathResource("bpmn/human_task_poc.bpmn"));
        parts.add("resources", new ClassPathResource("bpmn/review_sample.form"));
        var result = client.post().uri("/deployments").contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parts).retrieve().body(Map.class);
        log.info("DEPLOY response={}", result);
        return result;
    }
    public Map<?,?> start() {
        requireVersion();
        String id = "EX-POC-" + UUID.randomUUID().toString().substring(0,8);
        var variables = Map.of("exceptionId", id, "reviewNote", "", "reviewCompleted", false, "synthetic", true);
        var result = post("/process-instances", Map.of("processDefinitionId", PROCESS_ID, "processDefinitionVersion", -1,
                "variables", variables));
        log.info("START instanceKey={} exceptionId={}", result.get("processInstanceKey"), id);
        return result;
    }
    public Map<?,?> instance(String key) {
        checkKey(key);
        var result = client.get().uri("/process-instances/{key}",key).retrieve().body(Map.class);
        requireDemo(result);
        log.info("INSTANCE key={} state={}", key, result.get("state"));
        return result;
    }
    public Map<?,?> tasks(String instanceKey) {
        instance(instanceKey);
        return post("/user-tasks/search", Map.of("filter", Map.of("processInstanceKey", instanceKey)));
    }
    public Map<?,?> task(String key) {
        checkKey(key);
        var result = client.get().uri("/user-tasks/{key}",key).retrieve().body(Map.class);
        requireDemo(result);
        log.info("TASK key={} state={} assignee={}", key, result.get("state"), result.get("assignee"));
        return result;
    }
    public Map<String,Object> claim(String key) {
        var t = task(key);
        requireCreated(t);
        Object assigned = t.get("assignee");
        if (assigned != null && !assigned.toString().isBlank())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Task already assigned");
        client.post().uri("/user-tasks/{key}/assignment",key).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("assignee",username,"allowOverride",false,"action","claim")).retrieve().toBodilessEntity();
        log.info("CLAIM accepted key={} assignee={}", key, username);
        return Map.of("userTaskKey",key,"commandAccepted",true,"assignee",username);
    }
    public Map<String,Object> complete(String key) {
        var t = task(key);
        requireCreated(t);
        if (!username.equals(t.get("assignee")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Claim this task with configured DEV user first");
        client.post().uri("/user-tasks/{key}/completion",key).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("action","complete","variables",Map.of("reviewCompleted",true,
                        "reviewNote","Synthetic sample reviewed. No business approval."))).retrieve().toBodilessEntity();
        log.info("COMPLETE accepted key={}", key);
        return Map.of("userTaskKey",key,"commandAccepted",true);
    }
    public Map<?,?> variables(String key) {
        instance(key);
        return post("/variables/search", Map.of("filter",Map.of("processInstanceKey",key)));
    }
    private Map<?,?> post(String path, Map<String,?> body) {
        return client.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(Map.class);
    }
    static void checkKey(String key) {
        if (key == null || !key.matches("[0-9]{1,19}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid key; use decimal string");
    }
    static void requireDemo(Map<?,?> data) {
        if (!PROCESS_ID.equals(data.get("processDefinitionId")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only S1-ST-24 demo process is allowed");
    }
    static void requireCreated(Map<?,?> t) {
        if (!"CREATED".equals(t.get("state")))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Task must be in CREATED state; refresh after indexing");
    }
}

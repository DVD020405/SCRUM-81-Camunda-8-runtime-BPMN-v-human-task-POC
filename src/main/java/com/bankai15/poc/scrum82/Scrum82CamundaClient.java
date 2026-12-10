package com.bankai15.poc.scrum82;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

@Component
@Profile("scrum82")
public class Scrum82CamundaClient {
    private final RestClient rest;
    public Scrum82CamundaClient(@Value("${scrum82.camunda-url}") String url,
            @Value("${scrum82.camunda-user}") String user,
            @Value("${scrum82.camunda-password}") String password) {
        URI uri = URI.create(url);
        if (!"http".equals(uri.getScheme()) || !("localhost".equals(uri.getHost())
                || "127.0.0.1".equals(uri.getHost())) || !"/v2".equals(uri.getPath())
                || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("Use local http://127.0.0.1:<port>/v2 only");
        }
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(15));
        rest = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeaders(h -> { if (!user.isBlank()) h.setBasicAuth(user, password); }).build();
    }
    public Map<?,?> get(String path, Object... args) {
        return rest.get().uri(path,args).retrieve().body(Map.class);
    }
    public Map<?,?> post(String path, Object body) {
        return rest.post().uri(path).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(Map.class);
    }
    public void command(String path, String key, Object body) {
        rest.post().uri(path,key).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().toBodilessEntity();
    }
    public Map<?,?> deploy(String file) {
        var parts = new LinkedMultiValueMap<String,Object>();
        parts.add("resources", new ClassPathResource("scrum82/" + file));
        return rest.post().uri("/deployments").contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parts).retrieve().body(Map.class);
    }
}

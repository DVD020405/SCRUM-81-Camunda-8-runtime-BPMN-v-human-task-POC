package com.bankai15.poc.scrum82;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("scrum82")
public class MockResultWorker {
    private static final Logger LOG = LoggerFactory.getLogger(MockResultWorker.class);
    public static final String TYPE = "scrum82-persist-mock-result";
    public static final Set<String> MODES = Set.of("success", "transient_error", "permanent_error", "after_commit_failure");
    private final MockResultRepository db;
    private final Scrum82CamundaClient camunda;
    public MockResultWorker(MockResultRepository db, Scrum82CamundaClient camunda) {
        this.db = db; this.camunda = camunda;
    }
    @Scheduled(fixedDelay = 1000)
    public void poll() {
        try {
            Map<?,?> response = camunda.post("/jobs/activation", Map.of(
                "type", TYPE, "worker", "scrum82-java-worker", "timeout", 30000,
                "maxJobsToActivate", 1, "requestTimeout", 1000,
                "fetchVariable", List.of("operationId", "exceptionId", "testMode")));
            if (response != null && response.get("jobs") instanceof List<?> jobs) {
                for (Object job : jobs) if (job instanceof Map<?,?> m) handle(m);
            }
        } catch (Exception e) {
            LOG.warn("ACTIVATION_ERROR type={} detail={}", TYPE, e.getClass().getSimpleName());
        }
    }
    private void handle(Map<?,?> job) {
        String key = String.valueOf(job.get("jobKey"));
        if (!key.matches("[0-9]+") || !(job.get("retries") instanceof Number n)) {
            LOG.warn("INVALID_ACTIVATION_RESPONSE"); return;
        }
        int retries = n.intValue();
        String instance = String.valueOf(job.get("processInstanceKey"));
        String op = "UNKNOWN";
        try {
            if (!(job.get("variables") instanceof Map<?,?> vars)) throw new IllegalArgumentException("MISSING_VARIABLES");
            op = id(vars.get("operationId"));
            String ex = id(vars.get("exceptionId"));
            String mode = String.valueOf(vars.get("testMode"));
            LOG.info("JOB_RECEIVED jobKey={} instance={} operation={} retries={} mode={}", key, instance, op, retries, mode);
            if (!MODES.contains(mode)) throw new IllegalArgumentException("INVALID_MODE");
            if (mode.equals("permanent_error")) throw new IllegalStateException("SIMULATED_PERMANENT_ERROR");
            if (mode.equals("transient_error") && retries == 3) throw new IllegalStateException("SIMULATED_TRANSIENT_ERROR");
            boolean inserted = db.saveOnce(op, ex);
            LOG.info("{} jobKey={} instance={} operation={}", inserted ? "DB_COMMITTED" : "DUPLICATE_SKIPPED", key, instance, op);
            if (mode.equals("after_commit_failure") && inserted) {
                LOG.warn("SIMULATED_ACK_LOSS jobKey={} instance={} operation={} timeoutMs=30000", key, instance, op);
                return; // No failure and no completion. Let the original lease expire.
            }
        } catch (Exception e) {
            int remaining = Math.max(0, retries - 1);
            String reason = (e instanceof IllegalArgumentException || e instanceof IllegalStateException)
                    ? e.getMessage() : "DATABASE_OR_TECHNICAL_ERROR";
            try {
                camunda.command("/jobs/{key}/failure", key, Map.of("retries", remaining,
                        "retryBackOff", 5000, "errorMessage", reason));
                LOG.warn("JOB_FAILED jobKey={} instance={} operation={} retries={} -> {} backoffMs=5000 reason={}", key, instance, op, retries, remaining, reason);
                if (remaining == 0) LOG.warn("RETRIES_EXHAUSTED jobKey={} instance={}", key, instance);
            } catch (Exception cmdError) {
                LOG.warn("FAIL_COMMAND_UNKNOWN jobKey={} instance={} operation={} detail={}", key, instance, op, cmdError.getClass().getSimpleName());
            }
            return;
        }
        try {
            camunda.command("/jobs/{key}/completion", key, Map.of("variables", Map.of("resultPersisted", true)));
            LOG.info("JOB_COMPLETED jobKey={} instance={} operation={}", key, instance, op);
        } catch (Exception e) {
            // Completion may already have been accepted. Do not blindly send Fail.
            LOG.warn("COMPLETION_UNKNOWN jobKey={} instance={} operation={} detail={}", key, instance, op, e.getClass().getSimpleName());
        }
    }
    static String id(Object value) {
        if (!(value instanceof String s) || !s.matches("[A-Za-z0-9_-]{1,100}"))
            throw new IllegalArgumentException("INVALID_MOCK_ID");
        return s;
    }
}

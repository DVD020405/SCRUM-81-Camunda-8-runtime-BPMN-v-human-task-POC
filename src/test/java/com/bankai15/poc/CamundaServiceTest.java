package com.bankai15.poc;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
class CamundaServiceTest {
    @Test void keysAreStrings() { assertDoesNotThrow(() -> CamundaService.checkKey("2251799813685249"));
        assertThrows(ResponseStatusException.class, () -> CamundaService.checkKey("../other")); }
    @Test void rejectsOtherProcess() { assertThrows(ResponseStatusException.class,
        () -> CamundaService.requireDemo(Map.of("processDefinitionId","unrelated"))); }
    @Test void allowsDemoProcess() { assertDoesNotThrow(() -> CamundaService.requireDemo(Map.of("processDefinitionId",CamundaService.PROCESS_ID))); }
    @Test void rejectsCompletedTask() { assertThrows(ResponseStatusException.class,
        () -> CamundaService.requireCreated(Map.of("state","COMPLETED"))); }
    @Test void acceptsCreatedTask() { assertDoesNotThrow(() -> CamundaService.requireCreated(Map.of("state","CREATED"))); }
    @Test void rejectsRemoteUrl() { assertThrows(IllegalArgumentException.class,
        () -> new CamundaService("https://example.com/v2","demo","example","8.10.10")); }
}

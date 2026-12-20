package dev.telecompay.bff;
import dev.telecompay.bff.BffDtos.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="ai-investigator",url="${services.ai-url}")
public interface AiClient {
 @PostMapping("/internal/ai/investigate")
 IncidentResponse investigate(@RequestHeader("Authorization") String bearer,
    @RequestHeader("X-Correlation-ID") String trace,
    @RequestBody IncidentRequest request);
}

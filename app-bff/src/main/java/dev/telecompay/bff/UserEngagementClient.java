package dev.telecompay.bff;
import dev.telecompay.bff.BffDtos.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="user-engagement",url="${services.user-url}")
public interface UserEngagementClient {
 @PostMapping("/internal/auth/register") AuthResponse register(@RequestHeader("X-Correlation-ID") String correlation, @RequestBody RegisterRequest r);
 @PostMapping("/internal/auth/login") AuthResponse login(@RequestHeader("X-Correlation-ID") String correlation, @RequestBody LoginRequest r);
}

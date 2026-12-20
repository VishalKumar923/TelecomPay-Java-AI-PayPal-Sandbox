package dev.telecompay.ai;
import dev.telecompay.ai.AiDtos.*;
import jakarta.validation.Valid;
import org.slf4j.MDC;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/internal/ai")
public class AiController {
 private final IncidentInvestigator investigator;
 AiController(IncidentInvestigator investigator){this.investigator=investigator;}
 @PostMapping("/investigate")
 public IncidentResponse investigate(@AuthenticationPrincipal Jwt jwt,
    @RequestHeader("Authorization") String authorization,
    @Valid @RequestBody IncidentRequest request){
   return investigator.investigate(jwt,authorization,MDC.get("correlationId"),request);
 }
}

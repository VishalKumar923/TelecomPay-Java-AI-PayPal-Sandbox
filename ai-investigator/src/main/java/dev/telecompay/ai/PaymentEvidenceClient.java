package dev.telecompay.ai;
import dev.telecompay.ai.AiDtos.PaymentDetail;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="ai-readonly-payment-evidence",url="${services.payment-url}")
public interface PaymentEvidenceClient {
 @GetMapping("/internal/transactions/{transactionId}")
 PaymentDetail detail(@RequestHeader("Authorization") String jwt,
    @RequestHeader("X-Correlation-ID") String correlationId,
    @PathVariable("transactionId") String transactionId);
}

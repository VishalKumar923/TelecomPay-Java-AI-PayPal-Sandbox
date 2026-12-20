package dev.telecompay.bff;
import dev.telecompay.bff.BffDtos.*;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="jamaica-payment-proxy",url="${services.payment-url}")
public interface PaymentClient {
 @GetMapping("/internal/plans") List<PlanResponse> plans(@RequestHeader("Authorization") String bearer,@RequestParam("type") String type);
 @GetMapping("/internal/postpaid/bills/{msisdn}") BillResponse bill(@RequestHeader("Authorization") String bearer,@PathVariable String msisdn);
 @PostMapping("/internal/checkouts") CheckoutResponse checkout(@RequestHeader("Authorization") String bearer,@RequestHeader("X-Correlation-ID") String correlation,@RequestBody CheckoutRequest r);
 @PostMapping("/internal/transactions/{transactionId}/capture") TransactionResponse capture(@RequestHeader("Authorization") String bearer,@PathVariable String transactionId);
 @GetMapping("/internal/transactions/{transactionId}") TransactionResponse detail(@RequestHeader("Authorization") String bearer,@PathVariable String transactionId);
 @GetMapping("/internal/transactions") List<TransactionResponse> history(@RequestHeader("Authorization") String bearer);
}

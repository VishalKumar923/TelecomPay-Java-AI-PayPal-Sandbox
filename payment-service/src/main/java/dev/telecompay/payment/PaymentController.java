package dev.telecompay.payment;
import dev.telecompay.payment.PaymentDtos.*;
import jakarta.validation.Valid;
import java.util.List;
import org.slf4j.MDC;
import org.slf4j.Logger;import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/internal")
public class PaymentController {
 private final CheckoutService service;
 PaymentController(CheckoutService s){service=s;}
 @GetMapping("/plans") public List<PlanResponse> plans(@RequestParam(defaultValue="PREPAID") String type){return service.plans(type);}
 @GetMapping("/postpaid/bills/{msisdn}") public BillResponse bill(@AuthenticationPrincipal Jwt jwt,@PathVariable String msisdn){return service.bill(jwt,msisdn);}
 @PostMapping("/checkouts") @ResponseStatus(HttpStatus.CREATED)
 public CheckoutResponse checkout(@AuthenticationPrincipal Jwt jwt,@RequestHeader(value="X-Correlation-ID",required=false)String trace,@Valid @RequestBody CheckoutRequest req){
    return service.checkout(jwt,trace,req);
 }
 @PostMapping("/transactions/{transactionId}/capture")
 public TransactionResponse capture(@AuthenticationPrincipal Jwt jwt,@PathVariable String transactionId){return service.capture(jwt,transactionId);}
 @GetMapping("/transactions/{transactionId}")
 public TransactionResponse detail(@AuthenticationPrincipal Jwt jwt,@PathVariable String transactionId){return service.detail(jwt,transactionId);}
 @GetMapping("/transactions")
 public List<TransactionResponse> history(@AuthenticationPrincipal Jwt jwt){return service.history(jwt);}
}

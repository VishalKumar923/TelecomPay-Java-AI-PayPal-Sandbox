package dev.telecompay.bff;
import dev.telecompay.bff.BffDtos.*;
import jakarta.validation.Valid;
import java.util.List;
import org.slf4j.MDC;
import org.slf4j.Logger;import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1")
public class BffController {
 private static final Logger log=LoggerFactory.getLogger(BffController.class);
 private final UserEngagementClient identity; private final PaymentClient payment; private final AiClient ai;
 BffController(UserEngagementClient identity,PaymentClient payment,AiClient ai){this.identity=identity;this.payment=payment;this.ai=ai;}
 @PostMapping("/auth/register") @ResponseStatus(HttpStatus.CREATED)
 public AuthResponse register(@Valid @RequestBody RegisterRequest r){return identity.register(MDC.get("correlationId"),r);}
 @PostMapping("/auth/login") public AuthResponse login(@Valid @RequestBody LoginRequest r){return identity.login(MDC.get("correlationId"),r);}
 @GetMapping("/plans") public List<PlanResponse> plans(@RequestHeader("Authorization") String authorization,@RequestParam(defaultValue="PREPAID") String type){return payment.plans(authorization,type);}
 @GetMapping("/postpaid/bills/{msisdn}") public BillResponse bill(@RequestHeader("Authorization") String bearer,@PathVariable String msisdn){return payment.bill(bearer,msisdn);}
 @PostMapping("/payments/checkout") @ResponseStatus(HttpStatus.CREATED)
 public CheckoutResponse checkout(@RequestHeader("Authorization") String bearer,@Valid @RequestBody CheckoutRequest r){
   log.info("event=BFF_CHECKOUT_REQUEST itemType={} clientRequestId={}",r.itemType(),r.clientRequestId());
   return payment.checkout(bearer,MDC.get("correlationId"),r);
 }
 @PostMapping("/transactions/{transactionId}/capture") public TransactionResponse capture(@RequestHeader("Authorization") String bearer,@PathVariable String transactionId){return payment.capture(bearer,transactionId);}
 @GetMapping("/transactions/{transactionId}") public TransactionResponse detail(@RequestHeader("Authorization") String bearer,@PathVariable String transactionId){return payment.detail(bearer,transactionId);}
 @GetMapping("/transactions") public List<TransactionResponse> history(@RequestHeader("Authorization") String bearer){return payment.history(bearer);}
 @PostMapping("/ai/investigate") public IncidentResponse investigate(@RequestHeader("Authorization") String bearer,@Valid @RequestBody IncidentRequest request){return ai.investigate(bearer,MDC.get("correlationId"),request);}
 @GetMapping(value="/payments/return",produces="text/html") public String paypalReturn(){return "<h2>PayPal approval returned</h2><p>Open Postman and call Capture, then Get Transaction.</p>";}
 @GetMapping(value="/payments/cancel",produces="text/html") public String paypalCancel(){return "<h2>Checkout cancelled</h2><p>No payment was captured.</p>";}
}

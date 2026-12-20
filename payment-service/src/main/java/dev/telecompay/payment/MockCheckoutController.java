package dev.telecompay.payment;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
@RestController @ConditionalOnProperty(name="payment.mode",havingValue="MOCK",matchIfMissing=true)
public class MockCheckoutController {
 private final MockPaymentGateway mock;
 public MockCheckoutController(MockPaymentGateway mock){this.mock=mock;}
 @GetMapping(value="/mock-checkout",produces=MediaType.TEXT_HTML_VALUE)
 public String page(@RequestParam String orderId){
   return "<html><body style='font-family:Arial;margin:70px;text-align:center'><h2>TelecomPay — MOCK CHECKOUT</h2>"
    +"<p>No real money. Simulates PayPal's browser approval step.</p>"
    +"<form action='/mock-checkout/approve' method='post'><input type='hidden' name='orderId' value='"+orderId+"'/>"
    +"<button style='font-size:20px;padding:15px'>Approve test payment</button></form></body></html>";
 }
 @PostMapping(value="/mock-checkout/approve",produces=MediaType.TEXT_HTML_VALUE)
 public String approve(@RequestParam String orderId){mock.approve(orderId);return "<h2>Approved in MOCK mode</h2><p>Go back to Postman and call Capture.</p>";}
}

package dev.telecompay.payment;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;import org.slf4j.LoggerFactory;
@Component @ConditionalOnProperty(name="payment.mode",havingValue="PAYPAL")
public class PaypalGateway implements PaymentGateway {
 private static final Logger log=LoggerFactory.getLogger(PaypalGateway.class);
 private final RestClient api;
 private final String clientId,clientSecret,returnUrl,cancelUrl;
 public PaypalGateway(@Value("${paypal.base-url:https://api-m.sandbox.paypal.com}") String base,
    @Value("${paypal.client-id:}") String clientId,@Value("${paypal.client-secret:}") String secret,
    @Value("${paypal.return-url:http://localhost:8080/api/v1/payments/return}") String returnUrl,
    @Value("${paypal.cancel-url:http://localhost:8080/api/v1/payments/cancel}") String cancelUrl){
    if(clientId.isBlank()||secret.isBlank()) throw new IllegalStateException("PAYPAL mode requires PAYPAL_CLIENT_ID and PAYPAL_CLIENT_SECRET");
    SimpleClientHttpRequestFactory f=new SimpleClientHttpRequestFactory();f.setConnectTimeout(5000);f.setReadTimeout(15000);
    this.api=RestClient.builder().baseUrl(base).requestFactory(f).build();
    this.clientId=clientId;this.clientSecret=secret;this.returnUrl=returnUrl;this.cancelUrl=cancelUrl;
 }
 private String token(){
   try {
    JsonNode n=api.post().uri("/v1/oauth2/token").headers(h->h.setBasicAuth(clientId,clientSecret))
       .contentType(MediaType.APPLICATION_FORM_URLENCODED).body("grant_type=client_credentials")
       .retrieve().body(JsonNode.class);
    if(n==null||!n.hasNonNull("access_token"))throw new IllegalStateException("Missing PayPal token");
    return n.path("access_token").asText();
   }catch(RestClientResponseException e){throw gatewayError(e);}
 }
 @Override public Created createOrder(String transactionId,BigDecimal amount,String currency){
   Map<String,Object> body=Map.of(
     "intent","CAPTURE",
     "purchase_units",List.of(Map.of("reference_id",transactionId,"custom_id",transactionId,
       "amount",Map.of("currency_code",currency,"value",amount.setScale(2,RoundingMode.UNNECESSARY).toPlainString()))),
     "payment_source",Map.of("paypal",Map.of("experience_context",Map.of("return_url",returnUrl,"cancel_url",cancelUrl,"user_action","PAY_NOW")))
   );
   try{
      JsonNode n=api.post().uri("/v2/checkout/orders")
        .headers(h->{h.setBearerAuth(token());h.set("PayPal-Request-Id",transactionId);})
        .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
      if(n==null||!n.hasNonNull("id"))throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"PayPal did not return an order ID");
      String approval="";
      for(JsonNode link:n.path("links")){
        String rel=link.path("rel").asText();
        if(rel.equals("payer-action")||rel.equals("approve")){approval=link.path("href").asText();break;}
      }
      if(approval.isBlank())throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"PayPal approval link missing");
      log.info("event=PAYPAL_ORDER_CREATED orderId={}",n.path("id").asText());
      return new Created(n.path("id").asText(),approval);
   }catch(RestClientResponseException e){throw gatewayError(e);}
 }
 @Override public Captured captureOrder(String orderId,String tx,BigDecimal expectedAmount,String currency){
   try{
     // Reconcile BEFORE attempting a capture. This GET does not initiate a payment.
     JsonNode current=api.get().uri("/v2/checkout/orders/{id}",orderId)
         .headers(h->h.setBearerAuth(token())).retrieve().body(JsonNode.class);
     Captured already=inspectOrder(current,orderId,tx,expectedAmount,currency);
     if(already.completed()){
       log.info("event=PAYPAL_CAPTURE_RECONCILED orderId={} captureId={}",orderId,already.captureId());
       return already;
     }
     // If PayPal has ANY capture object, even PENDING/DECLINED, don't submit
     // another capture. If the order is COMPLETED but the capture is missing,
     // fail safely instead of making a duplicate payment attempt.
     if(hasCapture(current) || !"APPROVED".equals(current.path("status").asText())){
       log.warn("event=PAYPAL_CAPTURE_NOT_READY orderId={} status={}",orderId,already.gatewayStatus());
       return already;
     }
     // Only an APPROVED order with no existing capture may be captured.
     JsonNode n=api.post().uri("/v2/checkout/orders/{id}/capture",orderId)
         .headers(h->{h.setBearerAuth(token());h.set("PayPal-Request-Id","capture-"+tx);})
         .contentType(MediaType.APPLICATION_JSON).body(Map.of()).retrieve().body(JsonNode.class);
     Captured result=inspectOrder(n,orderId,tx,expectedAmount,currency);
     log.info("event=PAYPAL_CAPTURE_RESPONSE orderId={} completed={} status={}",orderId,result.completed(),result.gatewayStatus());
     return result;
   }catch(RestClientResponseException e){throw gatewayError(e);}
 }

 /** Validates an existing PayPal Orders v2 JSON document, including the nested capture.
  *  In a real response reference_id is usually on the purchase unit, while
  *  custom_id may be on the capture (NOT the purchase unit).
  */
 static Captured inspectOrder(JsonNode n,String orderId,String tx,BigDecimal expectedAmount,String currency){
   if(n==null || !orderId.equals(n.path("id").asText()))
     throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"PayPal order ID mismatch");
   String orderStatus=n.path("status").asText("UNKNOWN");
   Captured nonCompleted=null;
   for(JsonNode unit:n.path("purchase_units")){
     String reference=unit.path("reference_id").asText("");
     String unitCustom=unit.path("custom_id").asText("");
     for(JsonNode cap:unit.path("payments").path("captures")){
       String captureCustom=cap.path("custom_id").asText("");
       // Require at least one matching identity and reject conflicting fields.
       if(!(tx.equals(reference)||tx.equals(unitCustom)||tx.equals(captureCustom)) ||
          (!reference.isBlank()&&!tx.equals(reference)) ||
          (!unitCustom.isBlank()&&!tx.equals(unitCustom)) ||
          (!captureCustom.isBlank()&&!tx.equals(captureCustom)))
         throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"PayPal capture reference mismatch");
       String amountText=cap.path("amount").path("value").asText("");
       BigDecimal capturedAmount;
       try{capturedAmount=new BigDecimal(amountText);}
       catch(NumberFormatException ex){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"PayPal capture amount missing or invalid");}
       if(expectedAmount.compareTo(capturedAmount)!=0 ||
          !currency.equals(cap.path("amount").path("currency_code").asText()))
         throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"PayPal capture amount/currency mismatch");
       String captureId=cap.path("id").asText("");
       if(captureId.isBlank())
         throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"PayPal capture ID missing");
       String captureStatus=cap.path("status").asText("UNKNOWN");
       if("COMPLETED".equals(captureStatus))return new Captured(true,captureId,"COMPLETED");
       nonCompleted=new Captured(false,captureId,captureStatus);
     }
   }
   if(nonCompleted!=null)return nonCompleted;
   if("COMPLETED".equals(orderStatus))
     throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Completed PayPal order has no matching capture");
   return new Captured(false,"",orderStatus);
 }
 private static boolean hasCapture(JsonNode n){
   if(n==null)return false;
   for(JsonNode unit:n.path("purchase_units"))
     if(unit.path("payments").path("captures").size()>0)return true;
   return false;
 }
 private ResponseStatusException gatewayError(RestClientResponseException e){
   log.error("event=PAYPAL_GATEWAY_HTTP_ERROR httpStatus={}",e.getStatusCode().value());
   return new ResponseStatusException(HttpStatus.BAD_GATEWAY,"PayPal API request failed; inspect sanitized backend logs");
 }
}

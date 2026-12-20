package dev.telecompay.payment;
import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Component @ConditionalOnProperty(name="payment.mode",havingValue="MOCK",matchIfMissing=true)
public class MockPaymentGateway implements PaymentGateway {
 private final ConcurrentMap<String,Boolean> approved=new ConcurrentHashMap<>();
 @Override public Created createOrder(String transactionId,BigDecimal amount,String currency){
    String orderId="MOCK-"+transactionId;approved.putIfAbsent(orderId,false);
    return new Created(orderId,"http://localhost:8082/mock-checkout?orderId="+orderId);
 }
 @Override public Captured captureOrder(String orderId,String tx,BigDecimal amount,String currency){
   if(!Boolean.TRUE.equals(approved.get(orderId)))throw new ResponseStatusException(HttpStatus.CONFLICT,"Mock checkout not approved in browser yet");
   return new Captured(true,"MOCK-CAPTURE-"+tx,"COMPLETED");
 }
 public boolean approved(String id){return Boolean.TRUE.equals(approved.get(id));}
 public void approve(String id){if(!approved.containsKey(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Mock checkout missing");approved.put(id,true);}
}

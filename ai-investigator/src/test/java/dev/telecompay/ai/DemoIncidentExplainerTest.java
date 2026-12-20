package dev.telecompay.ai;
import dev.telecompay.ai.AiDtos.PaymentDetail;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class DemoIncidentExplainerTest {
 @Test void pendingDoesNotClaimProviderSuccess() {
   var tx=new PaymentDetail("id","PREPAID_PLAN","Daily Data","8765551234",
     new BigDecimal("2.00"),"USD","PENDING","NOT_STARTED","order",null);
   var result=new DemoIncidentExplainer().explain(tx);
   assertTrue(result.explanation().contains("NOT been verified"));
   assertTrue(result.nextChecks().stream().anyMatch(s->s.contains("read-only")));
 }
 @Test void fulfilledCallsOutSimulatedActivation(){
   var tx=new PaymentDetail("id","POSTPAID_BILL","Postpaid bill","8765556789",
     new BigDecimal("19.99"),"USD","FULFILLED","DEMO_BILL_SETTLED","order","capture");
   var result=new DemoIncidentExplainer().explain(tx);
   assertTrue(result.explanation().contains("simulated telecom fulfillment"));
 }
}

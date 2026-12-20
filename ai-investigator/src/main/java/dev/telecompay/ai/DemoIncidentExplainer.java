package dev.telecompay.ai;
import dev.telecompay.ai.AiDtos.PaymentDetail;
import java.util.List;
import org.springframework.stereotype.Component;
@Component
public class DemoIncidentExplainer {
 public record Assessment(String explanation,List<String> nextChecks){}
 public Assessment explain(PaymentDetail tx){
   String status=tx.paymentStatus();
   if("FULFILLED".equals(status))
     return new Assessment("Local MySQL shows FULFILLED and demo fulfillment '"+tx.fulfillmentStatus()+"'. " +
       "This is simulated telecom fulfillment, not evidence of a live BSS provisioning call.",
       List.of("Confirm local capture ID is present", "Check corresponding PayPal capture status independently if needed"));
   if("PENDING".equals(status))
     return new Assessment("Local status is PENDING. The PayPal provider status has NOT been verified by this AI endpoint. " +
       "The application may be pending because the capture is pending or response validation/reconciliation failed.",
       List.of("GET PayPal Orders v2 order details using server-side credentials (read-only)",
          "Inspect purchase_units[].payments.captures[].status and capture ID", 
          "Compare PayPal reference_id/custom_id and amount/currency with transaction", 
          "Do not retry capture until the existing payment status is verified"));
   if("AWAITING_APPROVAL".equals(status))
     return new Assessment("The app recorded an order awaiting buyer approval. This is not proof of payment capture.",
       List.of("Confirm whether the buyer approved the PayPal order", "Check the order read-only before capture"));
   if("CAPTURED".equals(status))
     return new Assessment("The local record says CAPTURED but telecom demo fulfillment is not complete.",
       List.of("Review fulfillment logs and simulated activation processing", "Keep capture and fulfillment as separate statuses"));
   return new Assessment("Local payment status: "+status+". No direct PayPal provider lookup was performed.",
       List.of("Inspect transaction and gateway logs", "Check the PayPal order read-only"));
 }
}

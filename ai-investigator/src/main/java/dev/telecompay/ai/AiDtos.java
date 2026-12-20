package dev.telecompay.ai;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
public final class AiDtos {
 private AiDtos(){}
 public record IncidentRequest(
   @NotBlank @Pattern(regexp="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}") String transactionId,
   @NotBlank @Size(max=500) String question){}
 public record PaymentDetail(String transactionId,String itemType,String itemName,
   String msisdn,BigDecimal amount,String currencyCode,String paymentStatus,
   String fulfillmentStatus,String paypalOrderId,String paypalCaptureId){}
 public record KnowledgeExcerpt(String source,String text){}
 public record IncidentResponse(String transactionId,String mode,String localPaymentStatus,
   String fulfillmentStatus,boolean paypalStatusIndependentlyVerified,
   String explanation,List<String> recommendedChecks,
   List<KnowledgeExcerpt> knowledgeSources,List<String> logEvidence){}
}

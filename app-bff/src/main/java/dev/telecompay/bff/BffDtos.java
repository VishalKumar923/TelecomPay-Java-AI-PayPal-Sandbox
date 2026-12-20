package dev.telecompay.bff;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public final class BffDtos {
 private BffDtos(){}
 public record IncidentRequest(@NotBlank @Pattern(regexp="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}") String transactionId,@NotBlank @Size(max=500) String question){}
 public record KnowledgeExcerpt(String source,String text){}
 public record IncidentResponse(String transactionId,String mode,String localPaymentStatus,String fulfillmentStatus,
    boolean paypalStatusIndependentlyVerified,String explanation,java.util.List<String> recommendedChecks,
    java.util.List<KnowledgeExcerpt> knowledgeSources,java.util.List<String> logEvidence){}
 public record RegisterRequest(@NotBlank @Email String email,@NotBlank @Size(min=8) String password,@Pattern(regexp="[0-9]{10,15}") String msisdn,@NotBlank String tenantId){}
 public record LoginRequest(@NotBlank @Email String email,@NotBlank String password){}
 public record AuthResponse(String accessToken,String tokenType,Long customerId,String msisdn,String tenantId){}
 public record PlanResponse(Long id,String name,String type,BigDecimal price,String currencyCode,Integer validityDays,String benefits){}
 public record BillResponse(Long id,String msisdn,BigDecimal amountDue,String currencyCode,String dueDate,String status){}
 public record CheckoutRequest(@NotBlank String itemType,Long planId,Long billId,@NotBlank String msisdn,@NotBlank String clientRequestId){}
 public record CheckoutResponse(String transactionId,String paypalOrderId,String status,String approvalUrl,BigDecimal amount,String currencyCode){}
 public record TransactionResponse(String transactionId,String itemType,String itemName,String msisdn,BigDecimal amount,String currencyCode,String paymentStatus,String fulfillmentStatus,String paypalOrderId,String paypalCaptureId){}
}

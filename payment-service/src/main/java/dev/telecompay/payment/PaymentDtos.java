package dev.telecompay.payment;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public final class PaymentDtos {
 private PaymentDtos(){}
 public record PlanResponse(Long id,String name,String type,BigDecimal price,String currencyCode,Integer validityDays,String benefits){}
 public record BillResponse(Long id,String msisdn,BigDecimal amountDue,String currencyCode,String dueDate,String status){}
 public record CheckoutRequest(@NotBlank String itemType,Long planId,Long billId,@NotBlank String msisdn,@NotBlank String clientRequestId){}
 public record CheckoutResponse(String transactionId,String paypalOrderId,String status,String approvalUrl,BigDecimal amount,String currencyCode){}
 public record TransactionResponse(String transactionId,String itemType,String itemName,String msisdn,BigDecimal amount,String currencyCode,String paymentStatus,String fulfillmentStatus,String paypalOrderId,String paypalCaptureId){}
}

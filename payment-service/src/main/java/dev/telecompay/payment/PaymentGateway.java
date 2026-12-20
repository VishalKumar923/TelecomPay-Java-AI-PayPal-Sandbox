package dev.telecompay.payment;
import java.math.BigDecimal;
public interface PaymentGateway {
 record Created(String orderId,String approvalUrl){}
 record Captured(boolean completed,String captureId,String gatewayStatus){}
 Created createOrder(String transactionId,BigDecimal amount,String currency);
 Captured captureOrder(String orderId,String transactionId,BigDecimal expectedAmount,String expectedCurrency);
}

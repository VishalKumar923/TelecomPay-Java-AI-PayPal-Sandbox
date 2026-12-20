package dev.telecompay.ai;
import dev.telecompay.ai.AiDtos.PaymentDetail;
import java.util.Map;
/** Only a redacted, already authorized snapshot may leave the service for an LLM. */
public final class TransactionEvidence {
 private TransactionEvidence(){}
 public static Map<String,Object> sanitized(PaymentDetail tx){
   String phone=tx.msisdn()==null?"":tx.msisdn();
   String masked=phone.length()<=4?"****":"****"+phone.substring(phone.length()-4);
   return Map.of(
       "transactionId",tx.transactionId(),"itemType",tx.itemType(),
       "itemName",tx.itemName(),"maskedMsisdn",masked,
       "amount",tx.amount(),"currencyCode",tx.currencyCode(),
       "localPaymentStatus",tx.paymentStatus(),"fulfillmentStatus",tx.fulfillmentStatus(),
       "hasPayPalOrder",tx.paypalOrderId()!=null&&!tx.paypalOrderId().isBlank(),
       "hasPayPalCapture",tx.paypalCaptureId()!=null&&!tx.paypalCaptureId().isBlank());
 }
}

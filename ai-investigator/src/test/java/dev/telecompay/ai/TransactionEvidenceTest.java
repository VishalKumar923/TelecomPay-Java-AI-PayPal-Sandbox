package dev.telecompay.ai;
import dev.telecompay.ai.AiDtos.PaymentDetail;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class TransactionEvidenceTest {
 @Test void redactsMsisdnAndDoesNotExposePaypalIds(){
   var tx=new PaymentDetail("tx1","PREPAID_PLAN","Daily Data","8765551234",
     new BigDecimal("2.00"),"USD","PENDING","NOT_STARTED","order1",null);
   var safe=TransactionEvidence.sanitized(tx);
   assertEquals("****1234",safe.get("maskedMsisdn"));
   assertFalse(safe.containsValue("8765551234"));
   assertFalse(safe.containsValue("order1"));
 }
}

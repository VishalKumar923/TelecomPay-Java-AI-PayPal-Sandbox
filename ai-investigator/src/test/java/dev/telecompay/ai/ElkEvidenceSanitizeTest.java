package dev.telecompay.ai;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ElkEvidenceSanitizeTest {
 @Test void sanitizesCredentialsAndEmails(){
   String result=ElkEvidence.sanitize("event=PAYMENT_PENDING bearer abc.def.ghi password=secret123 user=a@example.test");
   assertFalse(result.contains("abc.def.ghi"));
   assertFalse(result.contains("secret123"));
   assertFalse(result.contains("a@example.test"));
 }
}

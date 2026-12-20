package dev.telecompay.payment;

import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PaypalCaptureParsingTest {
  @Test void recognizesCaptureCustomIdEvenWhenUnitHasNoCustomId() throws Exception {
    String response = """
      {"id":"3VN75871RA427102X","status":"COMPLETED","purchase_units":[{
        "reference_id":"cf53c63b-37f6-42dd-b378-549a5a304045",
        "payments":{"captures":[{"id":"0CH2199033770520P","status":"COMPLETED",
          "amount":{"currency_code":"USD","value":"2.00"},
          "custom_id":"cf53c63b-37f6-42dd-b378-549a5a304045"}]}
      }]}
      """;
    PaymentGateway.Captured parsed=PaypalGateway.inspectOrder(
      new ObjectMapper().readTree(response),
      "3VN75871RA427102X",
      "cf53c63b-37f6-42dd-b378-549a5a304045",
      new BigDecimal("2.00"),"USD");
    assertTrue(parsed.completed());
    assertEquals("0CH2199033770520P",parsed.captureId());
  }
}

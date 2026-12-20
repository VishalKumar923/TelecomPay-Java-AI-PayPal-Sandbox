package dev.telecompay.payment;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.web.server.ResponseStatusException;
class MockPaymentGatewayTest {
 @Test void requiresBrowserApprovalBeforeCapture(){
   MockPaymentGateway gw=new MockPaymentGateway();
   var order=gw.createOrder("test-tx",new BigDecimal("5.00"),"USD");
   assertThrows(ResponseStatusException.class,()->gw.captureOrder(order.orderId(),"test-tx",new BigDecimal("5.00"),"USD"));
   gw.approve(order.orderId());
   assertTrue(gw.captureOrder(order.orderId(),"test-tx",new BigDecimal("5.00"),"USD").completed());
 }
}

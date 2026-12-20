package dev.telecompay.payment;
import dev.telecompay.payment.PaymentDtos.*;
import java.math.BigDecimal;
import java.util.*;
import org.slf4j.Logger;import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
@Service public class CheckoutService {
 private static final Logger log=LoggerFactory.getLogger(CheckoutService.class);
 private final PlanRepository plans;private final BillRepository bills;private final TransactionRepository transactions;private final PaymentGateway gateway;
 CheckoutService(PlanRepository p,BillRepository b,TransactionRepository t,PaymentGateway g){plans=p;bills=b;transactions=t;gateway=g;}
 public List<PlanResponse> plans(String type){
   if(!"PREPAID".equalsIgnoreCase(type))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Only PREPAID plans in catalog; POSTPAID uses bills");
   return plans.findAllByTypeIgnoreCase(type).stream().map(p->new PlanResponse(p.id,p.name,p.type,p.price,p.currencyCode,p.validityDays,p.benefits)).toList();
 }
 public BillResponse bill(Jwt jwt,String msisdn){
   verifyMsisdn(jwt,msisdn);
   PostpaidBill b=bills.findFirstByMsisdnAndStatus(msisdn,"UNPAID").orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"No unpaid bill for number"));
   return new BillResponse(b.id,b.msisdn,b.amountDue,b.currencyCode,b.dueDate.toString(),b.status);
 }
 public CheckoutResponse checkout(Jwt jwt,String correlation,CheckoutRequest req){
   verifyMsisdn(jwt,req.msisdn());
   if(req.clientRequestId().length()>80 || !req.clientRequestId().matches("[a-zA-Z0-9_-]+"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid clientRequestId");
   String customer=jwt.getSubject();
   Optional<PaymentTransaction> existing=transactions.findByClientRequestId(req.clientRequestId());
   if(existing.isPresent()){
     PaymentTransaction old=existing.get();
     if(!old.customerId.equals(customer)||!old.msisdn.equals(req.msisdn())||!old.itemType.equals(req.itemType())||
       !Objects.equals(old.planId,req.planId())||!Objects.equals(old.billId,req.billId()))
       throw new ResponseStatusException(HttpStatus.CONFLICT,"Idempotency key used for a different request");
     return checkoutDto(old);
   }
   PaymentTransaction tx=new PaymentTransaction();
   tx.transactionId=UUID.randomUUID().toString();tx.customerId=customer;tx.tenantId=jwt.getClaimAsString("tenantId");
   tx.msisdn=req.msisdn();tx.clientRequestId=req.clientRequestId();tx.correlationId=correlation;tx.itemType=req.itemType();
   if("PREPAID_PLAN".equals(req.itemType())){
     if(req.planId()==null||req.billId()!=null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Supply planId only");
     Plan plan=plans.findById(req.planId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Plan not found"));
     if(!"PREPAID".equals(plan.type))throw new ResponseStatusException(HttpStatus.CONFLICT,"Not a prepaid plan");
     tx.planId=plan.id;tx.itemName=plan.name;tx.amount=plan.price;tx.currencyCode=plan.currencyCode;
   }else if("POSTPAID_BILL".equals(req.itemType())){
     if(req.billId()==null||req.planId()!=null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Supply billId only");
     PostpaidBill b=bills.findById(req.billId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Bill not found"));
     if(!b.msisdn.equals(req.msisdn())||!"UNPAID".equals(b.status))throw new ResponseStatusException(HttpStatus.CONFLICT,"Bill unavailable");
     tx.billId=b.id;tx.itemName="Postpaid bill #"+b.id;tx.amount=b.amountDue;tx.currencyCode=b.currencyCode;
   }else throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"itemType must be PREPAID_PLAN or POSTPAID_BILL");
   // Save FIRST: even if PayPal is down, the initiation is traceable for reconciliation.
   tx=transactions.save(tx);
   log.info("event=TRANSACTION_INITIATED transactionId={} type={} amount={} currency={}",tx.transactionId,tx.itemType,tx.amount,tx.currencyCode);
   PaymentGateway.Created order=gateway.createOrder(tx.transactionId,tx.amount,tx.currencyCode);
   tx.paypalOrderId=order.orderId();tx.approvalUrl=order.approvalUrl();tx.paymentStatus="AWAITING_APPROVAL";
   transactions.save(tx);
   log.info("event=PAYMENT_ORDER_CREATED transactionId={} paypalOrderId={}",tx.transactionId,tx.paypalOrderId);
   return checkoutDto(tx);
 }
 public TransactionResponse capture(Jwt jwt,String id){
   PaymentTransaction tx=owned(jwt,id);
   if("FULFILLED".equals(tx.paymentStatus))return detailDto(tx); // local idempotency
   if(tx.paypalOrderId==null)throw new ResponseStatusException(HttpStatus.CONFLICT,"Gateway order not yet created");
   PaymentGateway.Captured cap=gateway.captureOrder(tx.paypalOrderId,tx.transactionId,tx.amount,tx.currencyCode);
   if(!cap.completed()){
     tx.paymentStatus="PENDING";transactions.save(tx);
     log.warn("event=PAYMENT_PENDING transactionId={} gatewayStatus={}",tx.transactionId,cap.gatewayStatus());
     return detailDto(tx);
   }
   tx.paypalCaptureId=cap.captureId();tx.paymentStatus="CAPTURED";transactions.save(tx);
   log.info("event=PAYMENT_CAPTURED transactionId={} captureId={}",tx.transactionId,tx.paypalCaptureId);
   // SIMULATED telecom step. Real system invokes BSS/utility proxy and uses retry/reconciliation.
   if("POSTPAID_BILL".equals(tx.itemType)){
     PostpaidBill b=bills.findById(tx.billId).orElseThrow();b.status="PAID";bills.save(b);
     tx.fulfillmentStatus="DEMO_BILL_SETTLED";
   }else{tx.fulfillmentStatus="DEMO_PLAN_ACTIVATED";}
   tx.paymentStatus="FULFILLED";transactions.save(tx);
   log.info("event=TELECOM_FULFILLMENT_SIMULATED transactionId={} result={}",tx.transactionId,tx.fulfillmentStatus);
   return detailDto(tx);
 }
 public TransactionResponse detail(Jwt jwt,String id){return detailDto(owned(jwt,id));}
 public List<TransactionResponse> history(Jwt jwt){return transactions.findAllByCustomerIdOrderByCreatedAtDesc(jwt.getSubject()).stream().map(this::detailDto).toList();}
 private PaymentTransaction owned(Jwt jwt,String id){
   PaymentTransaction tx=transactions.findByTransactionId(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Transaction not found"));
   if(!tx.customerId.equals(jwt.getSubject()))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Transaction not found");
   return tx;
 }
 private void verifyMsisdn(Jwt jwt,String msisdn){
   if(!Objects.equals(jwt.getClaimAsString("msisdn"),msisdn)||!"JM".equals(jwt.getClaimAsString("tenantId")))
      throw new ResponseStatusException(HttpStatus.FORBIDDEN,"This demo permits only the logged-in user's Jamaica line");
 }
 private CheckoutResponse checkoutDto(PaymentTransaction t){return new CheckoutResponse(t.transactionId,t.paypalOrderId,t.paymentStatus,t.approvalUrl,t.amount,t.currencyCode);}
 private TransactionResponse detailDto(PaymentTransaction t){return new TransactionResponse(t.transactionId,t.itemType,t.itemName,t.msisdn,t.amount,t.currencyCode,t.paymentStatus,t.fulfillmentStatus,t.paypalOrderId,t.paypalCaptureId);}
}

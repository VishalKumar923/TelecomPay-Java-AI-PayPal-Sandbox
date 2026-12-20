package dev.telecompay.payment;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
@Entity @Table(name="transaction_history",indexes={@Index(name="idx_customer",columnList="customer_id")})
public class PaymentTransaction {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Version public Long version;
 @Column(nullable=false,unique=true,length=60) public String transactionId;
 @Column(nullable=false) public String customerId;
 @Column(nullable=false) public String tenantId;
 @Column(nullable=false) public String msisdn;
 @Column(nullable=false) public String itemType;
 public Long planId;
 public Long billId;
 @Column(nullable=false) public String itemName;
 @Column(nullable=false,precision=12,scale=2) public BigDecimal amount;
 @Column(nullable=false) public String currencyCode;
 @Column(nullable=false,unique=true) public String clientRequestId;
 public String correlationId;
 @Column(nullable=false) public String paymentStatus="INITIATED";
 @Column(nullable=false) public String fulfillmentStatus="NOT_STARTED";
 public String paypalOrderId;
 public String paypalCaptureId;
 @Column(length=1000) public String approvalUrl;
 @Column(nullable=false) public Instant createdAt;
 public Instant updatedAt;
 @PrePersist public void insert(){this.createdAt=Instant.now();this.updatedAt=this.createdAt;}
 @PreUpdate public void update(){this.updatedAt=Instant.now();}
}

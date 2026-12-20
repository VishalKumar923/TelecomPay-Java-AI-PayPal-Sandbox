package dev.telecompay.payment;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="postpaid_bills")
public class PostpaidBill {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public String msisdn;
 @Column(nullable=false,precision=12,scale=2) public BigDecimal amountDue;
 @Column(nullable=false) public String currencyCode="USD";
 public LocalDate dueDate;
 @Column(nullable=false) public String status="UNPAID";
 protected PostpaidBill(){}
 public PostpaidBill(String msisdn,String amount){this.msisdn=msisdn;this.amountDue=new BigDecimal(amount);this.dueDate=LocalDate.now().plusDays(14);}
}

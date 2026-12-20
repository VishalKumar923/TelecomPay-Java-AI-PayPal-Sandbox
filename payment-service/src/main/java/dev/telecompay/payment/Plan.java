package dev.telecompay.payment;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="telecom_plans")
public class Plan {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public String name;
 @Column(nullable=false) public String type;
 @Column(nullable=false,precision=12,scale=2) public BigDecimal price;
 @Column(nullable=false) public String currencyCode;
 public Integer validityDays;
 public String benefits;
 protected Plan(){}
 public Plan(String name,String type,String amount,int validity,String benefits){this.name=name;this.type=type;this.price=new BigDecimal(amount);this.currencyCode="USD";this.validityDays=validity;this.benefits=benefits;}
}

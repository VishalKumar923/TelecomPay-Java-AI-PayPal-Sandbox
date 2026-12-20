package dev.telecompay.identity;
import jakarta.persistence.*;
@Entity @Table(name="customers", uniqueConstraints={@UniqueConstraint(columnNames="email")})
public class Customer {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(nullable=false,unique=true) public String email;
  @Column(nullable=false) public String passwordHash;
  @Column(nullable=false) public String msisdn;
  @Column(nullable=false) public String tenantId;
  protected Customer() {}
  public Customer(String email,String hash,String msisdn,String tenantId){this.email=email;this.passwordHash=hash;this.msisdn=msisdn;this.tenantId=tenantId;}
}

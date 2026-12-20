package dev.telecompay.payment;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BillRepository extends JpaRepository<PostpaidBill,Long>{Optional<PostpaidBill> findFirstByMsisdnAndStatus(String msisdn,String status);}

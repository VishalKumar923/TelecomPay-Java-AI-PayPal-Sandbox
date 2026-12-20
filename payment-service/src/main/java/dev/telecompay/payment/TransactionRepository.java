package dev.telecompay.payment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TransactionRepository extends JpaRepository<PaymentTransaction,Long>{
 Optional<PaymentTransaction> findByTransactionId(String id);
 Optional<PaymentTransaction> findByClientRequestId(String id);
 List<PaymentTransaction> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);
}

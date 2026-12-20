package dev.telecompay.payment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PlanRepository extends JpaRepository<Plan,Long>{List<Plan> findAllByTypeIgnoreCase(String type);}

package lk.ousl.shield.policy.repository;

import java.util.List;
import lk.ousl.shield.policy.model.Policy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PolicyRepository extends JpaRepository<Policy, String> {

    @Query("select p.policyNumber from Policy p")
    List<String> policyNumbers();
}

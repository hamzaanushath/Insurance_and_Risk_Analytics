package lk.ousl.shield.policy.repository;

import lk.ousl.shield.policy.model.Policy;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PolicyRepository extends JpaRepository<Policy, String> {
}

package lk.ousl.shield.policy.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import lk.ousl.shield.policy.model.Policy;
import lk.ousl.shield.policy.model.PolicyStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class PolicyRepositoryTest {

    @Autowired
    private PolicyRepository policies;

    @Test
    void storesAndReadsAPolicy() {
        policies.save(new Policy(
                "SM-10001", "A. Perera", "WP-CAB-1001",
                PolicyStatus.ACTIVE, new BigDecimal("5000000"), new BigDecimal("25000")));

        assertThat(policies.findById("SM-10001")).isPresent();
        assertThat(policies.policyNumbers()).containsExactly("SM-10001");
    }
}

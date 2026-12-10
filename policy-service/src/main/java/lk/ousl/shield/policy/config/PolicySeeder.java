package lk.ousl.shield.policy.config;

import java.math.BigDecimal;
import lk.ousl.shield.policy.model.Policy;
import lk.ousl.shield.policy.model.PolicyStatus;
import lk.ousl.shield.policy.repository.PolicyRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PolicySeeder {

    @Bean
    ApplicationRunner seedPolicies(PolicyRepository policies) {
        return args -> {
            if (policies.count() > 0) {
                return;
            }
            policies.save(new Policy(
                    "SM-10001", "A. Perera", "WP-CAB-1001",
                    PolicyStatus.ACTIVE, new BigDecimal("5000000"), new BigDecimal("25000")));
            policies.save(new Policy(
                    "SM-10002", "N. Silva", "WP-CAB-1002",
                    PolicyStatus.LAPSED, new BigDecimal("3000000"), new BigDecimal("25000")));
        };
    }
}

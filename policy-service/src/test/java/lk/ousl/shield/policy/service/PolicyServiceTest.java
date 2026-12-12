package lk.ousl.shield.policy.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lk.ousl.shield.policy.dto.CreatePolicyRequest;
import lk.ousl.shield.policy.exception.PolicyAlreadyExistsException;
import lk.ousl.shield.policy.exception.PolicyNotFoundException;
import lk.ousl.shield.policy.model.Policy;
import lk.ousl.shield.policy.model.PolicyStatus;
import lk.ousl.shield.policy.repository.PolicyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PolicyServiceTest {

    @Mock
    private PolicyRepository policies;

    @Test
    void returnsAnActivePolicy() {
        when(policies.findById("SM-10001")).thenReturn(Optional.of(new Policy(
                "SM-10001", "A. Perera", "WP-CAB-1001",
                PolicyStatus.ACTIVE, new BigDecimal("5000000"), new BigDecimal("25000"))));

        var response = new PolicyService(policies).get("SM-10001");

        assertThat(response.status()).isEqualTo(PolicyStatus.ACTIVE);
        assertThat(response.coverLimit()).isEqualByComparingTo("5000000");
    }

    @Test
    void listsEveryHolder() {
        when(policies.findAll()).thenReturn(List.of(
                new Policy("SM-10001", "A. Perera", "WP-CAB-1001",
                        PolicyStatus.ACTIVE, new BigDecimal("5000000"), new BigDecimal("25000")),
                new Policy("SM-10002", "N. Silva", "WP-CAB-1002",
                        PolicyStatus.LAPSED, new BigDecimal("3000000"), new BigDecimal("25000"))));

        var response = new PolicyService(policies).list();

        assertThat(response).extracting(item -> item.policyNumber()).containsExactly("SM-10001", "SM-10002");
    }

    @Test
    void missingPolicyIsNotFound() {
        when(policies.findById("SM-99999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new PolicyService(policies).get("SM-99999"))
                .isInstanceOf(PolicyNotFoundException.class);
    }

    @Test
    void createsANewHolder() {
        var request = new CreatePolicyRequest(
                "SM-10003", "K. Fernando", "WP-CAB-1003",
                PolicyStatus.ACTIVE, new BigDecimal("4000000"), new BigDecimal("25000"));
        when(policies.existsById("SM-10003")).thenReturn(false);
        when(policies.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = new PolicyService(policies).create(request);

        assertThat(response.policyNumber()).isEqualTo("SM-10003");
        assertThat(response.status()).isEqualTo(PolicyStatus.ACTIVE);
        assertThat(response.holderName()).isEqualTo("K. Fernando");
    }

    @Test
    void duplicatePolicyNumberIsRejected() {
        var request = new CreatePolicyRequest(
                "SM-10001", "A. Perera", "WP-CAB-1001",
                PolicyStatus.ACTIVE, new BigDecimal("5000000"), new BigDecimal("25000"));
        when(policies.existsById("SM-10001")).thenReturn(true);

        assertThatThrownBy(() -> new PolicyService(policies).create(request))
                .isInstanceOf(PolicyAlreadyExistsException.class);
        verify(policies, never()).save(any());
    }
}

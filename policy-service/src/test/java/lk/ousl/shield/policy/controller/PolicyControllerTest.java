package lk.ousl.shield.policy.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import lk.ousl.shield.policy.dto.PolicyResponse;
import lk.ousl.shield.policy.exception.GlobalExceptionHandler;
import lk.ousl.shield.policy.exception.PolicyAlreadyExistsException;
import lk.ousl.shield.policy.exception.PolicyNotFoundException;
import lk.ousl.shield.policy.model.PolicyStatus;
import lk.ousl.shield.policy.service.PolicyService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class PolicyControllerTest {

    @Mock
    private PolicyService policies;

    @Test
    void getReturnsCoverage() throws Exception {
        when(policies.get("SM-10001")).thenReturn(new PolicyResponse(
                "SM-10001", "A. Perera", "WP-CAB-1001",
                PolicyStatus.ACTIVE, new BigDecimal("5000000"), new BigDecimal("25000")));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PolicyController(policies))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(get("/api/policies/SM-10001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void listReturnsEveryHolder() throws Exception {
        when(policies.list()).thenReturn(List.of(new PolicyResponse(
                "SM-10001", "A. Perera", "WP-CAB-1001",
                PolicyStatus.ACTIVE, new BigDecimal("5000000"), new BigDecimal("25000"))));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PolicyController(policies))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(get("/api/policies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].holderName").value("A. Perera"));
    }

    @Test
    void unknownPolicyReturns404() throws Exception {
        when(policies.get("SM-99999")).thenThrow(new PolicyNotFoundException("SM-99999"));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PolicyController(policies))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(get("/api/policies/SM-99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createReturnsTheNewHolder() throws Exception {
        when(policies.create(any())).thenReturn(new PolicyResponse(
                "SM-10003", "K. Fernando", "WP-CAB-1003",
                PolicyStatus.ACTIVE, new BigDecimal("4000000"), new BigDecimal("25000")));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PolicyController(policies))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(post("/api/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"policyNumber":"SM-10003","holderName":"K. Fernando",
                                 "vehicleRegistration":"WP-CAB-1003","status":"ACTIVE",
                                 "coverLimit":4000000,"deductible":25000}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.policyNumber").value("SM-10003"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void duplicatePolicyReturnsConflict() throws Exception {
        when(policies.create(any())).thenThrow(new PolicyAlreadyExistsException("SM-10001"));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PolicyController(policies))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(post("/api/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"policyNumber":"SM-10001","holderName":"A. Perera",
                                 "vehicleRegistration":"WP-CAB-1001","status":"ACTIVE",
                                 "coverLimit":5000000,"deductible":25000}
                                """))
                .andExpect(status().isConflict());
    }
}

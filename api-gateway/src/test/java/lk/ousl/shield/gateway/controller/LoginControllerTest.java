package lk.ousl.shield.gateway.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import lk.ousl.shield.gateway.dto.LoginRequest;
import lk.ousl.shield.gateway.dto.LoginResponse;
import lk.ousl.shield.gateway.exception.GlobalExceptionHandler;
import lk.ousl.shield.gateway.exception.SignInRejectedException;
import lk.ousl.shield.gateway.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class LoginControllerTest {

    @Mock
    private AuthService auth;

    @Test
    void loginReturnsTheToken() throws Exception {
        when(auth.login(new LoginRequest("Thasneem", "password")))
                .thenReturn(new LoginResponse("token-1", "Thasneem", "Thasneem"));
        var mockMvc = MockMvcBuilders.standaloneSetup(new LoginController(auth)).build();

        mockMvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"Thasneem\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-1"))
                .andExpect(jsonPath("$.userId").value("Thasneem"));
    }

    @Test
    void loginRejectsABadPassword() throws Exception {
        when(auth.login(new LoginRequest("Thasneem", "nope"))).thenThrow(new SignInRejectedException());
        var mockMvc = MockMvcBuilders.standaloneSetup(new LoginController(auth))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"Thasneem\",\"password\":\"nope\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("User ID or password is not recognised"));
    }
}

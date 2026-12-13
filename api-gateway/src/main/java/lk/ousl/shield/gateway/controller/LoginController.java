package lk.ousl.shield.gateway.controller;

import lk.ousl.shield.gateway.dto.LoginRequest;
import lk.ousl.shield.gateway.dto.LoginResponse;
import lk.ousl.shield.gateway.service.AuthService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LoginController {

    private final AuthService auth;

    public LoginController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/api/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return auth.login(request);
    }
}

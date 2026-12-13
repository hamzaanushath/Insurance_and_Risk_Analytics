package lk.ousl.shield.gateway.service;

import java.time.Clock;
import lk.ousl.shield.gateway.dto.LoginRequest;
import lk.ousl.shield.gateway.dto.LoginResponse;
import lk.ousl.shield.gateway.exception.SignInRejectedException;
import lk.ousl.shield.gateway.model.DeskUser;
import lk.ousl.shield.gateway.repository.DeskUserRepository;
import lk.ousl.shield.gateway.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final DeskUserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Clock clock;

    public AuthService(DeskUserRepository users, PasswordEncoder encoder, JwtService jwt, Clock clock) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.clock = clock;
    }

    public LoginResponse login(LoginRequest request) {
        if (request == null || blank(request.userId()) || blank(request.password())) {
            throw new SignInRejectedException();
        }
        DeskUser user = users.findByUserIdIgnoreCase(request.userId().trim())
                .orElseThrow(SignInRejectedException::new);
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw new SignInRejectedException();
        }
        user.setLastAccessedAt(clock.instant());
        users.save(user);
        return new LoginResponse(jwt.issue(user.getUserId()), user.getUserId(), user.getFullName());
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}

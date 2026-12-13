package lk.ousl.shield.gateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import lk.ousl.shield.gateway.dto.LoginRequest;
import lk.ousl.shield.gateway.exception.SignInRejectedException;
import lk.ousl.shield.gateway.model.DeskUser;
import lk.ousl.shield.gateway.repository.DeskUserRepository;
import lk.ousl.shield.gateway.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private final Instant now = Instant.parse("2026-12-13T05:00:00Z");
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtService jwt = new JwtService("shield-mutual-desk-signing-key-2026", Duration.ofHours(1), Clock.fixed(now, ZoneOffset.UTC));

    @Mock
    private DeskUserRepository users;

    @Test
    void loginReturnsATokenAndRecordsTheVisit() {
        var user = new DeskUser("Zazna", "Zazna", encoder.encode("password"), null, now);
        when(users.findByUserIdIgnoreCase("zazna")).thenReturn(Optional.of(user));
        var auth = new AuthService(users, encoder, jwt, Clock.fixed(now, ZoneOffset.UTC));

        var response = auth.login(new LoginRequest("zazna", "password"));

        assertThat(response.userId()).isEqualTo("Zazna");
        assertThat(response.fullName()).isEqualTo("Zazna");
        assertThat(jwt.subject(response.token())).isEqualTo("Zazna");
        assertThat(user.getLastAccessedAt()).isEqualTo(now);
        verify(users).save(user);
    }

    @Test
    void loginRejectsAnUnknownUserOrAWrongPassword() {
        when(users.findByUserIdIgnoreCase("Anushath")).thenReturn(Optional.empty());
        var auth = new AuthService(users, encoder, jwt, Clock.fixed(now, ZoneOffset.UTC));

        assertThatThrownBy(() -> auth.login(new LoginRequest("Anushath", "password")))
                .isInstanceOf(SignInRejectedException.class);
        assertThatThrownBy(() -> auth.login(new LoginRequest("  ", "password")))
                .isInstanceOf(SignInRejectedException.class);
        assertThatThrownBy(() -> auth.login(null)).isInstanceOf(SignInRejectedException.class);
    }

    @Test
    void loginRejectsAWrongPassword() {
        var user = new DeskUser("Ashan", "Ashan", encoder.encode("password"), null, now);
        when(users.findByUserIdIgnoreCase("Ashan")).thenReturn(Optional.of(user));
        var auth = new AuthService(users, encoder, jwt, Clock.fixed(now, ZoneOffset.UTC));

        assertThatThrownBy(() -> auth.login(new LoginRequest("Ashan", "other")))
                .isInstanceOf(SignInRejectedException.class);
        verify(users, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void loginRejectsABlankPasswordOrUserId() {
        var auth = new AuthService(users, encoder, jwt, Clock.fixed(now, ZoneOffset.UTC));

        assertThatThrownBy(() -> auth.login(new LoginRequest("Anushath", "  ")))
                .isInstanceOf(SignInRejectedException.class);
        assertThatThrownBy(() -> auth.login(new LoginRequest("Anushath", null)))
                .isInstanceOf(SignInRejectedException.class);
        assertThatThrownBy(() -> auth.login(new LoginRequest(null, "password")))
                .isInstanceOf(SignInRejectedException.class);
    }
}

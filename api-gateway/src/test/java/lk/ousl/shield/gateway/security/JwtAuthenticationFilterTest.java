package lk.ousl.shield.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {

    private final JwtService jwt = new JwtService(
            "shield-mutual-desk-signing-key-2026",
            Duration.ofHours(1),
            Clock.fixed(Instant.parse("2026-12-13T05:00:00Z"), ZoneOffset.UTC));
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt);

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void acceptsABearerToken() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + jwt.issue("Fazna"));
        FilterChain chain = (req, res) -> assertThat(SecurityContextHolder.getContext().getAuthentication().getName())
                .isEqualTo("Fazna");

        filter.doFilter(request, new MockHttpServletResponse(), chain);
    }

    @Test
    void acceptsALowerCaseBearerScheme() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "bearer " + jwt.issue("Anushath"));
        FilterChain chain = (req, res) -> assertThat(SecurityContextHolder.getContext().getAuthentication().getName())
                .isEqualTo("Anushath");

        filter.doFilter(request, new MockHttpServletResponse(), chain);
    }

    @Test
    void ignoresABadTokenAndStillContinues() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer not-a-token");
        var continued = new boolean[] {false};
        FilterChain chain = (req, res) -> continued[0] = true;

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertThat(continued[0]).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void continuesWhenTheCallerDoesNotSendABearerToken() throws Exception {
        var plain = new MockHttpServletRequest();
        var basic = new MockHttpServletRequest();
        basic.addHeader("Authorization", "Basic abc");
        var continued = new int[] {0};
        FilterChain chain = (req, res) -> continued[0]++;

        filter.doFilter(plain, new MockHttpServletResponse(), chain);
        filter.doFilter(basic, new MockHttpServletResponse(), chain);

        assertThat(continued[0]).isEqualTo(2);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}

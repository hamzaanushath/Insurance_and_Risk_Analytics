package lk.ousl.shield.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private final Instant now = Instant.parse("2026-12-13T05:00:00Z");
    private final JwtService jwt = new JwtService("shield-mutual-desk-signing-key-2026", Duration.ofHours(8), Clock.fixed(now, ZoneOffset.UTC));

    @Test
    void issuesATokenThatNamesTheUser() {
        String token = jwt.issue("Thasneem");

        assertThat(jwt.subject(token)).isEqualTo("Thasneem");
        assertThat(jwt.expiresAt(token)).isEqualTo(now.plus(Duration.ofHours(8)));
    }

    @Test
    void rejectsATamperedToken() {
        String token = jwt.issue("Ashan");
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThatThrownBy(() -> jwt.subject(tampered)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsAnExpiredToken() {
        String token = jwt.issue("Fazna");
        var later = new JwtService("shield-mutual-desk-signing-key-2026", Duration.ofHours(8),
                Clock.fixed(now.plus(Duration.ofHours(9)), ZoneOffset.UTC));

        assertThatThrownBy(() -> later.subject(token)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsABlankToken() {
        assertThatThrownBy(() -> jwt.subject("not-a-token")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> jwt.subject(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> jwt.expiresAt("not-a-token")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsATokenWithABlankSubjectOrABrokenPayload() throws Exception {
        long exp = now.plus(Duration.ofHours(1)).getEpochSecond();
        assertThatThrownBy(() -> jwt.subject(signed("{\"sub\":\"  \",\"exp\":" + exp + "}")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> jwt.subject(signed("not-json")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reportsAMissingSignatureAlgorithm() {
        var broken = new JwtService("shield-mutual-desk-signing-key-2026", Duration.ofHours(1),
                Clock.fixed(now, ZoneOffset.UTC), "not-a-mac");

        assertThatThrownBy(() -> broken.issue("Thasneem")).isInstanceOf(IllegalStateException.class);
    }

    private String signed(String body) throws Exception {
        String header = base64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = base64(body);
        String signingInput = header + "." + payload;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("shield-mutual-desk-signing-key-2026".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));
        return signingInput + "." + signature;
    }

    private static String base64(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}

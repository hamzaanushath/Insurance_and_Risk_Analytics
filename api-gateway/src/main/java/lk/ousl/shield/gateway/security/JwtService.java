package lk.ousl.shield.gateway.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class JwtService {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secret;
    private final Duration ttl;
    private final Clock clock;
    private final String algorithm;
    private final ObjectMapper json = new ObjectMapper();

    public JwtService(String secret, Duration ttl, Clock clock) {
        this(secret, ttl, clock, "HmacSHA256");
    }

    JwtService(String secret, Duration ttl, Clock clock, String algorithm) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttl = ttl;
        this.clock = clock;
        this.algorithm = algorithm;
    }

    public String issue(String userId) {
        String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        long exp = clock.instant().plus(ttl).getEpochSecond();
        ObjectNode body = json.createObjectNode();
        body.put("sub", userId);
        body.put("exp", exp);
        String payload = encode(body.toString());
        return header + "." + payload + "." + sign(header + "." + payload);
    }

    public String subject(String token) {
        String[] parts = token == null ? new String[0] : token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("token");
        }
        String signed = parts[0] + "." + parts[1];
        if (!MessageDigest.isEqual(sign(signed).getBytes(StandardCharsets.UTF_8), parts[2].getBytes(StandardCharsets.UTF_8))) {
            throw new IllegalArgumentException("signature");
        }
        try {
            JsonNode body = json.readTree(DECODER.decode(parts[1]));
            if (clock.instant().getEpochSecond() >= body.path("exp").asLong(0)) {
                throw new IllegalArgumentException("expired");
            }
            String sub = body.path("sub").asText("");
            if (sub.isBlank()) {
                throw new IllegalArgumentException("subject");
            }
            return sub;
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("token");
        }
    }

    private String encode(String value) {
        return ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(secret, algorithm));
            return ENCODER.encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("jwt", ex);
        }
    }

    public Instant expiresAt(String token) {
        String[] parts = token.split("\\.");
        try {
            return Instant.ofEpochSecond(json.readTree(DECODER.decode(parts[1])).path("exp").asLong());
        } catch (Exception ex) {
            throw new IllegalArgumentException("token");
        }
    }
}

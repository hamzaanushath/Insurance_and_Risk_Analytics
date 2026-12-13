package lk.ousl.shield.gateway.dto;

public record LoginResponse(String token, String userId, String fullName) {
}

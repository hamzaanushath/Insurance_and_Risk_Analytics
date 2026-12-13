package lk.ousl.shield.gateway.service;

import org.springframework.stereotype.Component;

@Component
public class RouteIndex {

    public String serviceFor(String method, String path) {
        if ("POST".equals(method) && "/api/claims".equals(path)) {
            return "claims-intake-service";
        }
        if ("GET".equals(method) && "/api/claims".equals(path)) {
            return "claims-status-service";
        }
        if ("GET".equals(method) && path.startsWith("/api/claims/")) {
            return "claims-status-service";
        }
        if ("POST".equals(method) && "/api/policies".equals(path)) {
            return "policy-service";
        }
        if ("GET".equals(method) && "/api/policies".equals(path)) {
            return "policy-service";
        }
        if ("GET".equals(method) && path.startsWith("/api/policies/")) {
            return "policy-service";
        }
        if ("GET".equals(method) && "/api/notifications".equals(path)) {
            return "notification-service";
        }
        if ("GET".equals(method) && path.startsWith("/api/notifications/")) {
            return "notification-service";
        }
        throw new IllegalArgumentException("No route for " + method + " " + path);
    }
}

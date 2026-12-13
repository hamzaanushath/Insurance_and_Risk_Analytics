package lk.ousl.shield.gateway.controller;

import java.util.List;
import lk.ousl.shield.gateway.client.ServiceDirectory;
import lk.ousl.shield.gateway.service.RouteIndex;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GatewayController {

    private final RouteIndex routes;
    private final ServiceDirectory directory;

    public GatewayController(RouteIndex routes, ServiceDirectory directory) {
        this.routes = routes;
        this.directory = directory;
    }

    @GetMapping("/api/gateway/routes")
    public List<String> routes() {
        return List.of(
                "POST /api/claims -> " + routes.serviceFor("POST", "/api/claims"),
                "GET /api/claims -> " + routes.serviceFor("GET", "/api/claims"),
                "GET /api/claims/{claimId} -> " + routes.serviceFor("GET", "/api/claims/{claimId}"),
                "POST /api/policies -> " + routes.serviceFor("POST", "/api/policies"),
                "GET /api/policies -> " + routes.serviceFor("GET", "/api/policies"),
                "GET /api/policies/{policyNumber} -> " + routes.serviceFor("GET", "/api/policies/{policyNumber}"),
                "GET /api/notifications -> " + routes.serviceFor("GET", "/api/notifications"),
                "GET /api/notifications/{claimId} -> " + routes.serviceFor("GET", "/api/notifications/{claimId}"));
    }

    @GetMapping("/api/gateway/services/{serviceId}")
    public List<String> instances(@PathVariable String serviceId) {
        return directory.instances(serviceId);
    }
}

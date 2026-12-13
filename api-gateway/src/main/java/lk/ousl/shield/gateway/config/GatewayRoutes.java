package lk.ousl.shield.gateway.config;

import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

@Configuration
public class GatewayRoutes {

    @Bean
    RouterFunction<ServerResponse> intakeRoute() {
        return route("claims-intake")
                .POST("/api/claims", http())
                .filter(lb("claims-intake-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> claimsRoute() {
        return route("claims-list")
                .GET("/api/claims", http())
                .filter(lb("claims-status-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> statusRoute() {
        return route("claims-status")
                .GET("/api/claims/{claimId}", http())
                .filter(lb("claims-status-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> policiesRoute() {
        return route("policies")
                .GET("/api/policies", http())
                .filter(lb("policy-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> policyRoute() {
        return route("policy")
                .GET("/api/policies/{policyNumber}", http())
                .filter(lb("policy-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> noticesRoute() {
        return route("notices")
                .GET("/api/notifications", http())
                .filter(lb("notification-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> noticeRoute() {
        return route("notice")
                .GET("/api/notifications/{claimId}", http())
                .filter(lb("notification-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> createPolicyRoute() {
        return route("policy-create")
                .POST("/api/policies", http())
                .filter(lb("policy-service"))
                .build();
    }
}

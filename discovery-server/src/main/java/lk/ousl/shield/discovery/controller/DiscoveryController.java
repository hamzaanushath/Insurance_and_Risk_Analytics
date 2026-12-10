package lk.ousl.shield.discovery.controller;

import lk.ousl.shield.discovery.dto.RegistryInfo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DiscoveryController {

    @GetMapping("/api/registry")
    public RegistryInfo info() {
        return new RegistryInfo("discovery-server", "Eureka registry for Shield Mutual claims");
    }
}

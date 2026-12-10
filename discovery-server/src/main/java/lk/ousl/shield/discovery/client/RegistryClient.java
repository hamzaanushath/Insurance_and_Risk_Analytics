package lk.ousl.shield.discovery.client;

import org.springframework.stereotype.Component;

@Component
public class RegistryClient {

    public String self() {
        return "discovery-server";
    }
}

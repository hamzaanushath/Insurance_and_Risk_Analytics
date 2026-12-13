package lk.ousl.shield.gateway.config;

import java.time.Instant;
import java.util.List;
import lk.ousl.shield.gateway.model.DeskUser;
import lk.ousl.shield.gateway.repository.DeskUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DeskUserSeeder {

    static final List<String> NAMES = List.of("Thasneem", "Ashan", "Fazna", "Anushath", "Zazna");

    @Bean
    ApplicationRunner seedDeskUsers(
            DeskUserRepository users,
            PasswordEncoder encoder,
            @Value("${app.desk.seed-password}") String seedPassword) {
        return args -> seedIfEmpty(users, encoder, seedPassword);
    }

    static void seedIfEmpty(DeskUserRepository users, PasswordEncoder encoder, String seedPassword) {
        if (users.count() > 0) {
            return;
        }
        String hash = encoder.encode(seedPassword);
        Instant created = Instant.now();
        for (String name : NAMES) {
            users.save(new DeskUser(name, name, hash, null, created));
        }
    }
}

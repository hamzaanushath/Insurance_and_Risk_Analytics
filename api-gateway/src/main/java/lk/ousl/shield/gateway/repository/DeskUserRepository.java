package lk.ousl.shield.gateway.repository;

import java.util.Optional;
import lk.ousl.shield.gateway.model.DeskUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeskUserRepository extends JpaRepository<DeskUser, String> {

    Optional<DeskUser> findByUserIdIgnoreCase(String userId);
}

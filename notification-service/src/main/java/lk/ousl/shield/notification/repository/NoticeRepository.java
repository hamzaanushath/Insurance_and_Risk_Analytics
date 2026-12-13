package lk.ousl.shield.notification.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.ousl.shield.notification.model.ClaimNotice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticeRepository extends JpaRepository<ClaimNotice, UUID> {

    Optional<ClaimNotice> findByClaimId(UUID claimId);

    List<ClaimNotice> findAllByOrderBySentAtDesc();
}

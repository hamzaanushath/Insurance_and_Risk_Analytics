package lk.ousl.shield.record.repository;

import java.util.List;
import java.util.UUID;
import lk.ousl.shield.record.model.ClaimRecord;
import lk.ousl.shield.record.model.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimRepository extends JpaRepository<ClaimRecord, UUID> {

    List<ClaimRecord> findAllByOrderBySubmittedAtDescIdDesc();

    List<ClaimRecord> findByStatus(ClaimStatus status);
}

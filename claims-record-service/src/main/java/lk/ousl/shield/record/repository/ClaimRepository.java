package lk.ousl.shield.record.repository;

import java.util.List;
import java.util.UUID;
import lk.ousl.shield.record.model.ClaimRecord;
import lk.ousl.shield.record.model.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ClaimRepository extends JpaRepository<ClaimRecord, UUID> {

    List<ClaimRecord> findAllByOrderBySubmittedAtDescIdDesc();

    @Query("select c.claimNumber from ClaimRecord c where c.claimNumber is not null")
    List<String> claimNumbers();

    List<ClaimRecord> findByStatus(ClaimStatus status);
}

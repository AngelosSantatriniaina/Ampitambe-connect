package mg.ampitambe.connect.member;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentVerificationRepository extends JpaRepository<StudentVerification, UUID> {

    Optional<StudentVerification> findFirstByUserIdOrderBySubmittedAtDesc(UUID userId);

    Optional<StudentVerification> findFirstByUserIdAndStatus(UUID userId, VerificationStatus status);

    @EntityGraph(attributePaths = {"user"})
    Page<StudentVerification> findByStatus(VerificationStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"user"})
    Page<StudentVerification> findAllBy(Pageable pageable);

    @EntityGraph(attributePaths = {"user"})
    Optional<StudentVerification> findDetailedById(UUID id);
}

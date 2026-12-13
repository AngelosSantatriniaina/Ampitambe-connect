package mg.ampitambe.connect.member;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, UUID> {

    Optional<StudentProfile> findByUserId(UUID userId);

    @EntityGraph(attributePaths = {"university", "program"})
    List<StudentProfile> findByUserIdIn(Collection<UUID> userIds);
}

package mg.ampitambe.connect.member;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UniversityRepository extends JpaRepository<University, UUID> {

    Optional<University> findByNameIgnoreCase(String name);

    List<University> findByNameContainingIgnoreCaseOrderByName(String fragment, Pageable pageable);
}

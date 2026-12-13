package mg.ampitambe.connect.member;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcademicProgramRepository extends JpaRepository<AcademicProgram, UUID> {

    Optional<AcademicProgram> findByUniversityIdAndNameIgnoreCase(UUID universityId, String name);

    List<AcademicProgram> findByUniversityIdOrderByName(UUID universityId);
}

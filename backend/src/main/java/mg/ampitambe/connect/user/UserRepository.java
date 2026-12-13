package mg.ampitambe.connect.user;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByGoogleSubject(String googleSubject);

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<User> findDetailedById(UUID id);

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<User> findDetailedByEmailIgnoreCase(String email);

    @Query("select distinct u from User u join u.roles r where r.name in :roleNames and u.status = :status")
    List<User> findByRoleNamesAndStatus(
            @Param("roleNames") Collection<String> roleNames, @Param("status") AccountStatus status);

    @Query("select count(u) from User u join u.roles r where r.name = :roleName")
    long countByRoleName(@Param("roleName") String roleName);

    @Query("""
            select u from User u
            where (:status is null or u.status = :status)
              and (:q is null or lower(u.email) like lower(concat('%', :q, '%'))
                   or exists (select 1 from mg.ampitambe.connect.member.StudentProfile p
                              where p.user = u
                                and lower(concat(p.firstNames, ' ', p.lastName)) like lower(concat('%', :q, '%'))))
            """)
    org.springframework.data.domain.Page<User> search(
            @Param("status") AccountStatus status, @Param("q") String q, org.springframework.data.domain.Pageable pageable);
}

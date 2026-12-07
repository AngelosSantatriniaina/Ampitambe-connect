package mg.ampitambe.connect.authentication;

import java.util.List;
import mg.ampitambe.connect.authentication.dto.UserSummary;
import mg.ampitambe.connect.member.StudentProfile;
import mg.ampitambe.connect.member.StudentProfileRepository;
import mg.ampitambe.connect.member.StudentVerification;
import mg.ampitambe.connect.member.StudentVerificationRepository;
import mg.ampitambe.connect.user.AccountStatus;
import mg.ampitambe.connect.user.User;
import mg.ampitambe.connect.user.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AccountMapper {

    private final UserRepository users;
    private final StudentProfileRepository profiles;
    private final StudentVerificationRepository verifications;

    public AccountMapper(
            UserRepository users, StudentProfileRepository profiles, StudentVerificationRepository verifications) {
        this.users = users;
        this.profiles = profiles;
        this.verifications = verifications;
    }

    @Transactional(readOnly = true)
    public UserSummary summary(java.util.UUID userId) {
        User user = users.findDetailedById(userId).orElseThrow();
        StudentProfile profile = profiles.findByUserId(userId).orElse(null);
        boolean approved = user.getStatus() == AccountStatus.APPROVED;
        List<String> roles = approved ? user.getRoles().stream().map(r -> r.getName()).sorted().toList() : List.of();
        List<String> perms = approved
                ? user.getRoles().stream()
                        .flatMap(r -> r.getPermissions().stream())
                        .map(p -> p.getCode())
                        .distinct()
                        .sorted()
                        .toList()
                : List.of();
        String reason = null;
        if (user.getStatus() == AccountStatus.REJECTED) {
            reason = verifications
                    .findFirstByUserIdOrderBySubmittedAtDesc(userId)
                    .map(StudentVerification::getRejectionReason)
                    .orElse(null);
        }
        return new UserSummary(
                user.getId(),
                user.getEmail(),
                profile == null ? null : profile.getFirstNames(),
                profile == null ? null : profile.getLastName(),
                user.getStatus().name(),
                roles,
                perms,
                reason);
    }
}

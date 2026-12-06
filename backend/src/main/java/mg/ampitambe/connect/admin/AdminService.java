package mg.ampitambe.connect.admin;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mg.ampitambe.connect.admin.dto.AdminUserItem;
import mg.ampitambe.connect.admin.dto.RegistrationItem;
import mg.ampitambe.connect.authentication.RefreshTokenRepository;
import mg.ampitambe.connect.common.audit.AuditService;
import mg.ampitambe.connect.common.exception.ApiException;
import mg.ampitambe.connect.common.storage.FileStorage;
import mg.ampitambe.connect.config.AppProperties;
import mg.ampitambe.connect.mail.MailService;
import mg.ampitambe.connect.member.StudentProfile;
import mg.ampitambe.connect.member.StudentProfileRepository;
import mg.ampitambe.connect.member.StudentVerification;
import mg.ampitambe.connect.member.StudentVerificationRepository;
import mg.ampitambe.connect.member.VerificationStatus;
import mg.ampitambe.connect.user.AccountStatus;
import mg.ampitambe.connect.user.Role;
import mg.ampitambe.connect.user.RoleRepository;
import mg.ampitambe.connect.user.User;
import mg.ampitambe.connect.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private static final Set<String> ASSIGNABLE = Set.of(Role.MEMBER, Role.MODERATOR, Role.ADMIN);

    private final StudentVerificationRepository verifications;
    private final StudentProfileRepository profiles;
    private final UserRepository users;
    private final RoleRepository roles;
    private final RefreshTokenRepository refreshTokens;
    private final FileStorage storage;
    private final AuditService audit;
    private final MailService mail;
    private final AppProperties props;

    public AdminService(
            StudentVerificationRepository verifications,
            StudentProfileRepository profiles,
            UserRepository users,
            RoleRepository roles,
            RefreshTokenRepository refreshTokens,
            FileStorage storage,
            AuditService audit,
            MailService mail,
            AppProperties props) {
        this.verifications = verifications;
        this.profiles = profiles;
        this.users = users;
        this.roles = roles;
        this.refreshTokens = refreshTokens;
        this.storage = storage;
        this.audit = audit;
        this.mail = mail;
        this.props = props;
    }

    // ------------------------------------------------------------ demandes d'inscription

    @Transactional(readOnly = true)
    public Page<RegistrationItem> listRegistrations(VerificationStatus status, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by("submittedAt").ascending());
        Page<StudentVerification> result = status == null ? verifications.findAllBy(pr) : verifications.findByStatus(status, pr);
        Map<UUID, StudentProfile> byUser = profiles
                .findByUserIdIn(result.stream().map(v -> v.getUser().getId()).toList())
                .stream()
                .collect(Collectors.toMap(p -> p.getUser().getId(), Function.identity()));
        return result.map(v -> toItem(v, byUser.get(v.getUser().getId())));
    }

    @Transactional(readOnly = true)
    public RegistrationItem getRegistration(UUID verificationId) {
        StudentVerification v = load(verificationId);
        StudentProfile p = profiles.findByUserId(v.getUser().getId()).orElse(null);
        return toItem(v, p);
    }

    private RegistrationItem toItem(StudentVerification v, StudentProfile p) {
        User u = v.getUser();
        return new RegistrationItem(
                v.getId(),
                u.getId(),
                p == null ? null : p.getFirstNames(),
                p == null ? null : p.getLastName(),
                u.getEmail(),
                u.getPhone(),
                p == null || p.getUniversity() == null ? null : p.getUniversity().getName(),
                p == null || p.getProgram() == null ? null : p.getProgram().getName(),
                p == null || p.getStudyLevel() == null ? null : p.getStudyLevel().name(),
                p == null ? null : p.getAcademicYear(),
                p == null ? null : p.getStudyCity(),
                v.getStatus().name(),
                v.getRejectionReason(),
                v.getSubmittedAt(),
                v.getReviewedAt());
    }

    /** Ouvre la carte d'un étudiant ; chaque consultation est tracée dans le journal d'audit. */
    @Transactional
    public InputStream openCard(UUID verificationId, UUID actorId, String ip) throws IOException {
        StudentVerification v = load(verificationId);
        audit.log(actorId, "CARD_VIEWED", "StudentVerification", verificationId, Map.of("userId", v.getUser().getId().toString()), ip);
        return storage.open(v.getCardFileKey());
    }

    @Transactional
    public void approve(UUID verificationId, Authentication auth, String ip) {
        UUID actorId = UUID.fromString(auth.getName());
        StudentVerification v = load(verificationId);
        requirePending(v);
        User target = v.getUser();
        User reviewer = users.getReferenceById(actorId);
        v.approve(reviewer);
        target.setStatus(AccountStatus.APPROVED);
        audit.log(actorId, "REGISTRATION_APPROVED", "User", target.getId(), Map.of("verificationId", verificationId.toString()), ip);
        mail.send(target.getEmail(), "Votre inscription est validée — AMPITAMBE CONNECT",
                "Bonne nouvelle : votre inscription a été validée. Vous pouvez vous connecter :\n" + props.frontendUrl() + "/login");
    }

    @Transactional
    public void reject(UUID verificationId, String reason, Authentication auth, String ip) {
        UUID actorId = UUID.fromString(auth.getName());
        StudentVerification v = load(verificationId);
        requirePending(v);
        User target = v.getUser();
        v.reject(users.getReferenceById(actorId), reason.trim());
        target.setStatus(AccountStatus.REJECTED);
        audit.log(actorId, "REGISTRATION_REJECTED", "User", target.getId(),
                Map.of("verificationId", verificationId.toString(), "reason", reason.trim()), ip);
        mail.send(target.getEmail(), "Votre demande d'inscription n'a pas pu être validée — AMPITAMBE CONNECT",
                "Motif : " + reason.trim() + "\n\nVous pouvez soumettre une nouvelle carte depuis votre espace :\n"
                        + props.frontendUrl() + "/login");
    }

    private StudentVerification load(UUID id) {
        return verifications.findDetailedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REGISTRATION_NOT_FOUND", "Demande introuvable."));
    }

    private void requirePending(StudentVerification v) {
        if (v.getStatus() != VerificationStatus.PENDING || v.getUser().getStatus() != AccountStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_REVIEWED", "Cette demande a déjà été traitée.");
        }
    }

    // ------------------------------------------------------------ comptes

    @Transactional(readOnly = true)
    public Page<AdminUserItem> listUsers(AccountStatus status, String q, int page, int size) {
        String query = q == null || q.isBlank() ? null : q.trim();
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by("createdAt").descending());
        Page<User> result = users.search(status, query, pr);
        Map<UUID, StudentProfile> byUser = profiles
                .findByUserIdIn(result.stream().map(User::getId).toList())
                .stream()
                .collect(Collectors.toMap(p -> p.getUser().getId(), Function.identity()));
        return result.map(u -> {
            StudentProfile p = byUser.get(u.getId());
            List<String> names = u.getRoles().stream().map(Role::getName).sorted().toList();
            return new AdminUserItem(u.getId(), p == null ? null : p.getFirstNames(), p == null ? null : p.getLastName(),
                    u.getEmail(), u.getStatus().name(), names, u.getLastLoginAt());
        });
    }

    @Transactional
    public void suspend(UUID targetId, Authentication auth, String ip) {
        User target = guardedTarget(targetId, auth);
        if (target.getStatus() != AccountStatus.APPROVED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATE", "Seul un compte actif peut être suspendu.");
        }
        target.setStatus(AccountStatus.SUSPENDED);
        refreshTokens.revokeAllForUser(targetId, java.time.Instant.now());
        audit.log(UUID.fromString(auth.getName()), "USER_SUSPENDED", "User", targetId, Map.of(), ip);
    }

    @Transactional
    public void reactivate(UUID targetId, Authentication auth, String ip) {
        User target = guardedTarget(targetId, auth);
        if (target.getStatus() != AccountStatus.SUSPENDED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATE", "Ce compte n'est pas suspendu.");
        }
        target.setStatus(AccountStatus.APPROVED);
        audit.log(UUID.fromString(auth.getName()), "USER_REACTIVATED", "User", targetId, Map.of(), ip);
    }

    /**
     * Attribue un rôle (MEMBER, MODERATOR ou ADMIN). SUPER_ADMIN n'est jamais attribuable par l'API.
     * Donner ou retirer ADMIN exige la permission USER_ROLE_ASSIGN_ADMIN (SUPER_ADMIN uniquement).
     */
    @Transactional
    public void assignRole(UUID targetId, String roleName, Authentication auth, String ip) {
        if (!ASSIGNABLE.contains(roleName)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ROLE_NOT_ASSIGNABLE", "Rôle non attribuable.");
        }
        boolean canAssignAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("PERM_USER_ROLE_ASSIGN_ADMIN"));
        User target = guardedTarget(targetId, auth);
        if (target.getStatus() != AccountStatus.APPROVED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATE", "Seul un compte actif peut changer de rôle.");
        }
        boolean touchesAdmin = roleName.equals(Role.ADMIN) || target.hasRole(Role.ADMIN);
        if (touchesAdmin && !canAssignAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Seul le super administrateur gère les administrateurs.");
        }
        String before = target.getRoles().stream().map(Role::getName).sorted().collect(Collectors.joining(","));
        target.getRoles().clear();
        target.getRoles().add(roles.findByName(Role.MEMBER).orElseThrow());
        if (!roleName.equals(Role.MEMBER)) {
            target.getRoles().add(roles.findByName(roleName).orElseThrow());
        }
        audit.log(UUID.fromString(auth.getName()), "USER_ROLE_CHANGED", "User", targetId,
                Map.of("before", before, "after", roleName), ip);
    }

    /** Interdit d'agir sur soi-même ou sur un SUPER_ADMIN. */
    private User guardedTarget(UUID targetId, Authentication auth) {
        if (targetId.toString().equals(auth.getName())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SELF_ACTION_FORBIDDEN", "Vous ne pouvez pas modifier votre propre compte.");
        }
        User target = users.findDetailedById(targetId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Compte introuvable."));
        if (target.hasRole(Role.SUPER_ADMIN)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SUPER_ADMIN_PROTECTED", "Le super administrateur est protégé.");
        }
        return target;
    }
}

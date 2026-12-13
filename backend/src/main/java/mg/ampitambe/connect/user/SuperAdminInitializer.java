package mg.ampitambe.connect.user;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import mg.ampitambe.connect.common.audit.AuditService;
import mg.ampitambe.connect.config.AppProperties;
import mg.ampitambe.connect.member.StudentProfile;
import mg.ampitambe.connect.member.StudentProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Création du premier SUPER_ADMIN au démarrage, jamais par l'interface publique. Ne fait rien s'il existe déjà un
 * SUPER_ADMIN ou si les variables INITIAL_SUPER_ADMIN_* ne sont pas renseignées. Le mot de passe vient de
 * l'environnement et est haché (BCrypt) ; il ne figure dans aucun fichier du dépôt.
 */
@Component
@Order(1)
public class SuperAdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperAdminInitializer.class);

    private final AppProperties props;
    private final UserRepository users;
    private final RoleRepository roles;
    private final StudentProfileRepository profiles;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    public SuperAdminInitializer(
            AppProperties props,
            UserRepository users,
            RoleRepository roles,
            StudentProfileRepository profiles,
            PasswordEncoder encoder,
            AuditService audit) {
        this.props = props;
        this.users = users;
        this.roles = roles;
        this.profiles = profiles;
        this.encoder = encoder;
        this.audit = audit;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var b = props.bootstrap();
        if (b == null || isBlank(b.superAdminEmail()) || isBlank(b.superAdminPassword())) {
            log.info("Aucun SUPER_ADMIN initial configuré (INITIAL_SUPER_ADMIN_EMAIL/PASSWORD absents).");
            return;
        }
        if (users.countByRoleName(Role.SUPER_ADMIN) > 0) {
            return;
        }
        String email = b.superAdminEmail().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            log.warn("L'e-mail du SUPER_ADMIN initial est déjà utilisé par un autre compte : création ignorée.");
            return;
        }
        if (b.superAdminPassword().length() < 12) {
            throw new IllegalStateException("INITIAL_SUPER_ADMIN_PASSWORD doit contenir au moins 12 caractères.");
        }
        User user = new User(UUID.randomUUID(), email);
        user.setPasswordHash(encoder.encode(b.superAdminPassword()));
        user.setStatus(AccountStatus.APPROVED);
        Instant now = Instant.now();
        user.setTermsAcceptedAt(now);
        user.setImageConsentAt(now);
        user.getRoles().add(roles.findByName(Role.MEMBER).orElseThrow());
        user.getRoles().add(roles.findByName(Role.SUPER_ADMIN).orElseThrow());
        users.save(user);
        profiles.save(new StudentProfile(
                UUID.randomUUID(),
                user,
                isBlank(b.superAdminLastName()) ? "Administrateur" : b.superAdminLastName().trim(),
                isBlank(b.superAdminFirstNames()) ? "Super" : b.superAdminFirstNames().trim()));
        audit.log(null, "SUPER_ADMIN_BOOTSTRAPPED", "User", user.getId(), Map.of(), "startup");
        log.info("SUPER_ADMIN initial créé : {}", email);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}

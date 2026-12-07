package mg.ampitambe.connect.authentication;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import mg.ampitambe.connect.authentication.dto.AuthResponse;
import mg.ampitambe.connect.authentication.dto.LoginRequest;
import mg.ampitambe.connect.authentication.dto.RegisterRequest;
import mg.ampitambe.connect.common.audit.AuditService;
import mg.ampitambe.connect.common.exception.ApiException;
import mg.ampitambe.connect.common.storage.FileObject;
import mg.ampitambe.connect.common.storage.FileObjectRepository;
import mg.ampitambe.connect.common.storage.FileStorage;
import mg.ampitambe.connect.common.storage.ImageProcessor;
import mg.ampitambe.connect.config.AppProperties;
import mg.ampitambe.connect.mail.MailService;
import mg.ampitambe.connect.member.AcademicProgram;
import mg.ampitambe.connect.member.AcademicProgramRepository;
import mg.ampitambe.connect.member.StudentProfile;
import mg.ampitambe.connect.member.StudentProfileRepository;
import mg.ampitambe.connect.member.StudentVerification;
import mg.ampitambe.connect.member.StudentVerificationRepository;
import mg.ampitambe.connect.member.University;
import mg.ampitambe.connect.member.UniversityRepository;
import mg.ampitambe.connect.security.jwt.JwtService;
import mg.ampitambe.connect.user.AccountStatus;
import mg.ampitambe.connect.user.Role;
import mg.ampitambe.connect.user.RoleRepository;
import mg.ampitambe.connect.user.User;
import mg.ampitambe.connect.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final int MAX_FAILED = 5;
    private static final Duration LOCK = Duration.ofMinutes(15);
    private static final Duration RESET_TTL = Duration.ofHours(1);

    private final UserRepository users;
    private final RoleRepository roles;
    private final UniversityRepository universities;
    private final AcademicProgramRepository programs;
    private final StudentProfileRepository profiles;
    private final StudentVerificationRepository verifications;
    private final FileObjectRepository fileObjects;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder encoder;
    private final PasswordPolicy policy;
    private final JwtService jwt;
    private final FileStorage storage;
    private final ImageProcessor images;
    private final AuditService audit;
    private final MailService mail;
    private final AdminNotifier notifier;
    private final AccountMapper mapper;
    private final GoogleIdentityVerifier google;
    private final AppProperties props;
    /** Hash factice : comparé quand l'e-mail est inconnu pour que le temps de réponse ne révèle pas l'existence du compte. */
    private final String dummyHash;

    public AuthService(
            UserRepository users,
            RoleRepository roles,
            UniversityRepository universities,
            AcademicProgramRepository programs,
            StudentProfileRepository profiles,
            StudentVerificationRepository verifications,
            FileObjectRepository fileObjects,
            RefreshTokenRepository refreshTokens,
            PasswordResetTokenRepository resetTokens,
            PasswordEncoder encoder,
            PasswordPolicy policy,
            JwtService jwt,
            FileStorage storage,
            ImageProcessor images,
            AuditService audit,
            MailService mail,
            AdminNotifier notifier,
            AccountMapper mapper,
            GoogleIdentityVerifier google,
            AppProperties props) {
        this.users = users;
        this.roles = roles;
        this.universities = universities;
        this.programs = programs;
        this.profiles = profiles;
        this.verifications = verifications;
        this.fileObjects = fileObjects;
        this.refreshTokens = refreshTokens;
        this.resetTokens = resetTokens;
        this.encoder = encoder;
        this.policy = policy;
        this.jwt = jwt;
        this.storage = storage;
        this.images = images;
        this.audit = audit;
        this.mail = mail;
        this.notifier = notifier;
        this.mapper = mapper;
        this.google = google;
        this.props = props;
        this.dummyHash = encoder.encode("dummy-password-for-timing");
    }

    // ---------------------------------------------------------------- inscription

    /** Crée un compte PENDING + profil + carte d'étudiant. Aucun jeton n'est émis : l'accès attend la validation admin. */
    @Transactional
    public void register(RegisterRequest req, MultipartFile card, String ip) {
        if (!req.termsAccepted() || !req.imageConsent()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CONSENT_REQUIRED",
                    "L'acceptation des conditions et du consentement à l'image est obligatoire.");
        }
        String email = req.email().trim().toLowerCase();
        if (!policy.isValid(req.password(), email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_WEAK",
                    "Mot de passe trop faible : 10 caractères minimum, avec lettres et chiffres.");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "Cette adresse e-mail est déjà utilisée.");
        }
        byte[] jpeg = readCard(card);

        UUID userId = UUID.randomUUID();
        User user = new User(userId, email);
        user.setPasswordHash(encoder.encode(req.password()));
        user.setPhone(blankToNull(req.phone()));
        user.setStatus(AccountStatus.PENDING);
        Instant now = Instant.now();
        user.setTermsAcceptedAt(now);
        user.setImageConsentAt(now);
        Role member = roles.findByName(Role.MEMBER).orElseThrow();
        user.getRoles().add(member);
        users.save(user);

        StudentProfile profile = new StudentProfile(
                UUID.randomUUID(), user, req.lastName().trim(), req.firstNames().trim());
        University university = findOrCreateUniversity(req.university().trim());
        profile.setUniversity(university);
        profile.setProgram(findOrCreateProgram(university, req.program().trim()));
        profile.setStudyLevel(req.studyLevel());
        profile.setAcademicYear(blankToNull(req.academicYear()));
        profile.setStudyCity(blankToNull(req.studyCity()));
        profiles.save(profile);

        storeCard(user, jpeg);
        audit.log(userId, "REGISTRATION_SUBMITTED", "User", userId, Map.of(), ip);
        notifier.newRegistration(profile.getFirstNames() + " " + profile.getLastName());
    }

    /** Nouvelle carte après un refus : le compte repasse en PENDING. */
    @Transactional
    public void resubmit(UUID userId, MultipartFile card, String ip) {
        User user = users.findById(userId).orElseThrow();
        if (user.getStatus() != AccountStatus.REJECTED) {
            throw new ApiException(HttpStatus.CONFLICT, "NOT_REJECTED", "Seule une demande refusée peut être soumise à nouveau.");
        }
        byte[] jpeg = readCard(card);
        storeCard(user, jpeg);
        user.setStatus(AccountStatus.PENDING);
        audit.log(userId, "REGISTRATION_RESUBMITTED", "User", userId, Map.of(), ip);
        StudentProfile p = profiles.findByUserId(userId).orElseThrow();
        notifier.newRegistration(p.getFirstNames() + " " + p.getLastName());
    }

    private byte[] readCard(MultipartFile card) {
        if (card == null || card.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CARD_REQUIRED", "La carte d'étudiant est obligatoire.");
        }
        try {
            return images.toJpeg(card.getBytes());
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "IMAGE_INVALID", "Lecture de l'image impossible.");
        }
    }

    private void storeCard(User user, byte[] jpeg) {
        String key = "cards/" + user.getId() + "/" + UUID.randomUUID() + ".jpg";
        try {
            storage.put(key, new ByteArrayInputStream(jpeg), "image/jpeg");
        } catch (IOException e) {
            log.error("Stockage de la carte impossible", e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "STORAGE_UNAVAILABLE",
                    "Le stockage est momentanément indisponible. Réessayez plus tard.");
        }
        try {
            fileObjects.save(new FileObject(UUID.randomUUID(), key, user.getId(), "STUDENT_CARD", jpeg.length, "image/jpeg"));
            verifications.save(new StudentVerification(UUID.randomUUID(), user, key));
        } catch (RuntimeException e) {
            // La base annule ; on retire le fichier orphelin pour ne pas consommer le quota.
            try {
                storage.delete(key);
            } catch (IOException ignored) {
                log.warn("Fichier orphelin non supprimé : {}", key);
            }
            throw e;
        }
    }

    private University findOrCreateUniversity(String name) {
        return universities.findByNameIgnoreCase(name)
                .orElseGet(() -> universities.save(new University(UUID.randomUUID(), name)));
    }

    private AcademicProgram findOrCreateProgram(University university, String name) {
        return programs.findByUniversityIdAndNameIgnoreCase(university.getId(), name)
                .orElseGet(() -> programs.save(new AcademicProgram(UUID.randomUUID(), university, name)));
    }

    // ---------------------------------------------------------------- connexion

    @Transactional(noRollbackFor = ApiException.class)
    public AuthResult login(LoginRequest req, String ip, String device) {
        String email = req.email().trim().toLowerCase();
        User user = users.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || user.getPasswordHash() == null) {
            encoder.matches(req.password(), dummyHash);
            throw invalidCredentials();
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "ACCOUNT_LOCKED",
                    "Compte temporairement verrouillé après plusieurs échecs. Réessayez dans quelques minutes.");
        }
        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            int failed = user.getFailedAttempts() + 1;
            user.setFailedAttempts(failed);
            if (failed >= MAX_FAILED) {
                user.setLockedUntil(Instant.now().plus(LOCK));
                user.setFailedAttempts(0);
                audit.log(user.getId(), "ACCOUNT_LOCKED", "User", user.getId(), Map.of(), ip);
            }
            throw invalidCredentials();
        }
        return completeLogin(user, ip, device, "LOGIN");
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthResult loginWithGoogle(String idToken, String ip, String device) {
        GoogleIdentityVerifier.GoogleIdentity identity = google.verify(idToken);
        User user = users.findByGoogleSubject(identity.subject()).orElse(null);
        if (user == null) {
            user = users.findByEmailIgnoreCase(identity.email()).orElseThrow(() -> new ApiException(
                    HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND",
                    "Aucun compte pour cette adresse Google. Inscrivez-vous d'abord avec votre carte d'étudiant."));
            if (user.getGoogleSubject() != null && !user.getGoogleSubject().equals(identity.subject())) {
                throw new ApiException(HttpStatus.CONFLICT, "GOOGLE_MISMATCH", "Ce compte est lié à un autre compte Google.");
            }
            user.setGoogleSubject(identity.subject());
            audit.log(user.getId(), "GOOGLE_LINKED", "User", user.getId(), Map.of(), ip);
        }
        return completeLogin(user, ip, device, "LOGIN_GOOGLE");
    }

    private AuthResult completeLogin(User user, String ip, String device, String action) {
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(Instant.now());
        audit.log(user.getId(), action, "User", user.getId(), Map.of("status", user.getStatus().name()), ip);
        return issue(user, device);
    }

    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "E-mail ou mot de passe incorrect.");
    }

    private AuthResult issue(User user, String device) {
        String raw = TokenHasher.newToken();
        refreshTokens.save(new RefreshToken(
                user.getId(), TokenHasher.hash(raw), Instant.now().plus(props.security().refreshTokenTtl()), truncate(device, 200)));
        return new AuthResult(
                new AuthResponse(jwt.issueAccessToken(user), jwt.accessTokenTtlSeconds(), mapper.summary(user.getId())), raw);
    }

    // ---------------------------------------------------------------- rafraîchissement

    /** Rotation : l'ancien jeton est révoqué. Un jeton déjà révoqué qu'on rejoue révoque toute la famille. */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResult refresh(String rawToken, String device) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "NO_REFRESH_TOKEN", "Session expirée.");
        }
        RefreshToken stored = refreshTokens.findByTokenHash(TokenHasher.hash(rawToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Session expirée."));
        if (stored.isRevoked()) {
            refreshTokens.revokeAllForUser(stored.getUserId(), Instant.now());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REUSED", "Session expirée.");
        }
        if (stored.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Session expirée.");
        }
        stored.revoke();
        User user = users.findById(stored.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Session expirée."));
        return issue(user, device);
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokens.findByTokenHash(TokenHasher.hash(rawToken)).ifPresent(RefreshToken::revoke);
    }

    // ---------------------------------------------------------------- mot de passe oublié

    /** Réponse identique que l'e-mail existe ou non, pour ne pas révéler les comptes. */
    @Transactional
    public void forgotPassword(String emailRaw, String ip) {
        String email = emailRaw.trim().toLowerCase();
        users.findByEmailIgnoreCase(email).ifPresent(user -> {
            String raw = TokenHasher.newToken();
            resetTokens.save(new PasswordResetToken(user.getId(), TokenHasher.hash(raw), Instant.now().plus(RESET_TTL)));
            audit.log(user.getId(), "PASSWORD_RESET_REQUESTED", "User", user.getId(), Map.of(), ip);
            mail.send(user.getEmail(), "Réinitialisation de votre mot de passe — AMPITAMBE CONNECT",
                    "Pour choisir un nouveau mot de passe (lien valable 1 heure) :\n"
                            + props.frontendUrl() + "/reset-password?token=" + raw
                            + "\n\nSi vous n'êtes pas à l'origine de cette demande, ignorez ce message.");
        });
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword, String ip) {
        PasswordResetToken token = resetTokens.findByTokenHash(TokenHasher.hash(rawToken))
                .filter(PasswordResetToken::isUsable)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "RESET_TOKEN_INVALID",
                        "Lien invalide ou expiré. Refaites une demande."));
        User user = users.findById(token.getUserId()).orElseThrow();
        if (!policy.isValid(newPassword, user.getEmail())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_WEAK",
                    "Mot de passe trop faible : 10 caractères minimum, avec lettres et chiffres.");
        }
        user.setPasswordHash(encoder.encode(newPassword));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        token.markUsed();
        refreshTokens.revokeAllForUser(user.getId(), Instant.now());
        audit.log(user.getId(), "PASSWORD_RESET", "User", user.getId(), Map.of(), ip);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String truncate(String s, int max) {
        return s == null ? null : s.length() <= max ? s : s.substring(0, max);
    }
}

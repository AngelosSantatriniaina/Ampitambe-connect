package mg.ampitambe.connect.member;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import mg.ampitambe.connect.authentication.AccountMapper;
import mg.ampitambe.connect.authentication.AuthService;
import mg.ampitambe.connect.authentication.dto.UserSummary;
import mg.ampitambe.connect.common.exception.ApiException;
import mg.ampitambe.connect.common.storage.FileStorage;
import mg.ampitambe.connect.security.jwt.CurrentUser;
import mg.ampitambe.connect.security.ratelimit.ClientIp;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Espace « mon compte » : accessible quel que soit le statut, pour voir l'état de sa demande. */
@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final AccountMapper mapper;
    private final AuthService auth;
    private final StudentVerificationRepository verifications;
    private final FileStorage storage;

    public MeController(
            AccountMapper mapper, AuthService auth, StudentVerificationRepository verifications, FileStorage storage) {
        this.mapper = mapper;
        this.auth = auth;
        this.verifications = verifications;
        this.storage = storage;
    }

    @GetMapping
    public UserSummary me(Authentication authentication) {
        return mapper.summary(CurrentUser.id(authentication));
    }

    @PostMapping(value = "/verification", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> resubmit(
            Authentication authentication, @RequestPart("card") MultipartFile card, HttpServletRequest http) {
        auth.resubmit(CurrentUser.id(authentication), card, ClientIp.of(http));
        return ResponseEntity.noContent().build();
    }

    /** Un étudiant ne peut voir que sa propre carte. */
    @GetMapping("/verification/card")
    public ResponseEntity<InputStreamResource> myCard(Authentication authentication) throws IOException {
        UUID userId = CurrentUser.id(authentication);
        StudentVerification v = verifications
                .findFirstByUserIdOrderBySubmittedAtDesc(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CARD_NOT_FOUND", "Aucune carte enregistrée."));
        InputStream in = storage.open(v.getCardFileKey());
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(new InputStreamResource(in));
    }
}

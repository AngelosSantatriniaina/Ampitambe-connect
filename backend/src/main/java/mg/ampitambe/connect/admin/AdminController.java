package mg.ampitambe.connect.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.UUID;
import mg.ampitambe.connect.admin.dto.AdminUserItem;
import mg.ampitambe.connect.admin.dto.RegistrationItem;
import mg.ampitambe.connect.admin.dto.RejectRequest;
import mg.ampitambe.connect.admin.dto.RoleRequest;
import mg.ampitambe.connect.member.VerificationStatus;
import mg.ampitambe.connect.security.jwt.CurrentUser;
import mg.ampitambe.connect.security.ratelimit.ClientIp;
import mg.ampitambe.connect.user.AccountStatus;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/registrations")
    @PreAuthorize("hasAuthority('PERM_REGISTRATION_REVIEW')")
    public Page<RegistrationItem> registrations(
            @RequestParam(required = false) VerificationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return admin.listRegistrations(status, page, size);
    }

    @GetMapping("/registrations/{id}")
    @PreAuthorize("hasAuthority('PERM_REGISTRATION_REVIEW')")
    public RegistrationItem registration(@PathVariable UUID id) {
        return admin.getRegistration(id);
    }

    @GetMapping("/registrations/{id}/card")
    @PreAuthorize("hasAuthority('PERM_REGISTRATION_REVIEW')")
    public ResponseEntity<InputStreamResource> card(@PathVariable UUID id, Authentication auth, HttpServletRequest http)
            throws IOException {
        var stream = admin.openCard(id, CurrentUser.id(auth), ClientIp.of(http));
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(new InputStreamResource(stream));
    }

    @PostMapping("/registrations/{id}/approve")
    @PreAuthorize("hasAuthority('PERM_REGISTRATION_REVIEW')")
    public ResponseEntity<Void> approve(@PathVariable UUID id, Authentication auth, HttpServletRequest http) {
        admin.approve(id, auth, ClientIp.of(http));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/registrations/{id}/reject")
    @PreAuthorize("hasAuthority('PERM_REGISTRATION_REVIEW')")
    public ResponseEntity<Void> reject(
            @PathVariable UUID id, @Valid @RequestBody RejectRequest body, Authentication auth, HttpServletRequest http) {
        admin.reject(id, body.reason(), auth, ClientIp.of(http));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('PERM_USER_SUSPEND') or hasAuthority('PERM_USER_ROLE_ASSIGN')")
    public Page<AdminUserItem> users(
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return admin.listUsers(status, q, page, size);
    }

    @PostMapping("/users/{id}/suspend")
    @PreAuthorize("hasAuthority('PERM_USER_SUSPEND')")
    public ResponseEntity<Void> suspend(@PathVariable UUID id, Authentication auth, HttpServletRequest http) {
        admin.suspend(id, auth, ClientIp.of(http));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/users/{id}/reactivate")
    @PreAuthorize("hasAuthority('PERM_USER_SUSPEND')")
    public ResponseEntity<Void> reactivate(@PathVariable UUID id, Authentication auth, HttpServletRequest http) {
        admin.reactivate(id, auth, ClientIp.of(http));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/users/{id}/role")
    @PreAuthorize("hasAuthority('PERM_USER_ROLE_ASSIGN')")
    public ResponseEntity<Void> role(
            @PathVariable UUID id, @Valid @RequestBody RoleRequest body, Authentication auth, HttpServletRequest http) {
        admin.assignRole(id, body.role(), auth, ClientIp.of(http));
        return ResponseEntity.noContent().build();
    }
}

package mg.ampitambe.connect.authentication;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import mg.ampitambe.connect.authentication.dto.AuthResponse;
import mg.ampitambe.connect.authentication.dto.ForgotPasswordRequest;
import mg.ampitambe.connect.authentication.dto.GoogleLoginRequest;
import mg.ampitambe.connect.authentication.dto.LoginRequest;
import mg.ampitambe.connect.authentication.dto.RegisterRequest;
import mg.ampitambe.connect.authentication.dto.ResetPasswordRequest;
import mg.ampitambe.connect.common.exception.ApiException;
import mg.ampitambe.connect.config.AppProperties;
import mg.ampitambe.connect.security.ratelimit.ClientIp;
import mg.ampitambe.connect.security.ratelimit.RateLimiter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    static final String REFRESH_COOKIE = "ampitambe_rt";
    private static final String COOKIE_PATH = "/api/v1/auth";

    private final AuthService auth;
    private final RateLimiter limiter;
    private final AppProperties props;
    private final GoogleIdentityVerifier google;

    public AuthController(AuthService auth, RateLimiter limiter, AppProperties props, GoogleIdentityVerifier google) {
        this.auth = auth;
        this.limiter = limiter;
        this.props = props;
        this.google = google;
    }

    /** Indique au frontend si le bouton Google doit être proposé (l'identifiant client Google est public). */
    @org.springframework.web.bind.annotation.GetMapping("/config")
    public java.util.Map<String, Object> config() {
        return google.isConfigured()
                ? java.util.Map.of("googleEnabled", true, "googleClientId", props.security().googleClientId())
                : java.util.Map.of("googleEnabled", false);
    }

    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> register(
            @Valid @ModelAttribute RegisterRequest request,
            @RequestPart("card") MultipartFile card,
            HttpServletRequest http) {
        String ip = ClientIp.of(http);
        limit("register:" + ip, 5, Duration.ofHours(1));
        auth.register(request, card, ip);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/login")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request, HttpServletRequest http, HttpServletResponse response) {
        String ip = ClientIp.of(http);
        limit("login:" + ip, 20, Duration.ofMinutes(15));
        return withCookie(auth.login(request, ip, http.getHeader("User-Agent")), response);
    }

    @PostMapping("/google")
    public AuthResponse google(
            @Valid @RequestBody GoogleLoginRequest request, HttpServletRequest http, HttpServletResponse response) {
        String ip = ClientIp.of(http);
        limit("google:" + ip, 20, Duration.ofMinutes(15));
        return withCookie(auth.loginWithGoogle(request.idToken(), ip, http.getHeader("User-Agent")), response);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(HttpServletRequest http, HttpServletResponse response) {
        checkOrigin(http);
        limit("refresh:" + ClientIp.of(http), 60, Duration.ofMinutes(1));
        try {
            return withCookie(auth.refresh(readCookie(http), http.getHeader("User-Agent")), response);
        } catch (ApiException e) {
            clearCookie(response);
            throw e;
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest http, HttpServletResponse response) {
        checkOrigin(http);
        auth.logout(readCookie(http));
        clearCookie(response);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgot(@Valid @RequestBody ForgotPasswordRequest request, HttpServletRequest http) {
        String ip = ClientIp.of(http);
        limit("forgot:" + ip, 5, Duration.ofHours(1));
        auth.forgotPassword(request.email(), ip);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> reset(@Valid @RequestBody ResetPasswordRequest request, HttpServletRequest http) {
        String ip = ClientIp.of(http);
        limit("reset:" + ip, 10, Duration.ofHours(1));
        auth.resetPassword(request.token(), request.password(), ip);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ utilitaires

    private void limit(String key, int max, Duration window) {
        if (!limiter.tryAcquire(key, max, window)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Trop de tentatives. Réessayez plus tard.");
        }
    }

    /** Protège les routes qui s'appuient sur le cookie : une requête venant d'un autre site est refusée. */
    private void checkOrigin(HttpServletRequest http) {
        String origin = http.getHeader(HttpHeaders.ORIGIN);
        if (origin != null && !props.cors().allowedOrigins().contains(origin)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ORIGIN_NOT_ALLOWED", "Origine non autorisée.");
        }
    }

    private AuthResponse withCookie(AuthResult result, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, result.refreshToken())
                .httpOnly(true)
                .secure(props.security().cookieSecure())
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(props.security().refreshTokenTtl())
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return result.response();
    }

    private void clearCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(props.security().cookieSecure())
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private static String readCookie(HttpServletRequest http) {
        Cookie[] cookies = http.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie c : cookies) {
            if (REFRESH_COOKIE.equals(c.getName())) {
                return c.getValue();
            }
        }
        return null;
    }
}

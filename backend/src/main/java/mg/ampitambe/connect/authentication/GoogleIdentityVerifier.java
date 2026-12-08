package mg.ampitambe.connect.authentication;

import java.util.List;
import mg.ampitambe.connect.common.exception.ApiException;
import mg.ampitambe.connect.config.AppProperties;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

/**
 * Vérifie côté serveur un jeton d'identité Google (Google Identity Services) : signature (clés publiques de Google),
 * émetteur, audience = notre client ID, e-mail vérifié, expiration. Service externe : nécessite GOOGLE_CLIENT_ID.
 */
@Component
public class GoogleIdentityVerifier {

    public record GoogleIdentity(String subject, String email) {}

    private static final String JWKS = "https://www.googleapis.com/oauth2/v3/certs";

    private final AppProperties props;
    private volatile NimbusJwtDecoder decoder;

    public GoogleIdentityVerifier(AppProperties props) {
        this.props = props;
    }

    public boolean isConfigured() {
        String id = props.security().googleClientId();
        return id != null && !id.isBlank();
    }

    private NimbusJwtDecoder decoder() {
        if (decoder == null) {
            synchronized (this) {
                if (decoder == null) {
                    NimbusJwtDecoder d = NimbusJwtDecoder.withJwkSetUri(JWKS).build();
                    OAuth2TokenValidator<Jwt> issuer = jwt -> {
                        String iss = jwt.getIssuer() == null ? "" : jwt.getIssuer().toString();
                        return List.of("accounts.google.com", "https://accounts.google.com").contains(iss)
                                ? org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.success()
                                : org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.failure(
                                        new org.springframework.security.oauth2.core.OAuth2Error("invalid_issuer"));
                    };
                    OAuth2TokenValidator<Jwt> audience = jwt -> jwt.getAudience().contains(props.security().googleClientId())
                            ? org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.success()
                            : org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.failure(
                                    new org.springframework.security.oauth2.core.OAuth2Error("invalid_audience"));
                    d.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                            JwtValidators.createDefault(), issuer, audience));
                    decoder = d;
                }
            }
        }
        return decoder;
    }

    public GoogleIdentity verify(String idToken) {
        if (!isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "GOOGLE_NOT_CONFIGURED",
                    "La connexion Google n'est pas configurée.");
        }
        try {
            Jwt jwt = decoder().decode(idToken);
            Boolean verified = jwt.getClaim("email_verified");
            String email = jwt.getClaimAsString("email");
            if (!Boolean.TRUE.equals(verified) || email == null) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "GOOGLE_EMAIL_UNVERIFIED",
                        "L'adresse e-mail Google n'est pas vérifiée.");
            }
            return new GoogleIdentity(jwt.getSubject(), email.toLowerCase());
        } catch (JwtException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "GOOGLE_TOKEN_INVALID", "Jeton Google invalide.");
        }
    }
}

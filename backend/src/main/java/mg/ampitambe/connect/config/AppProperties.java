package mg.ampitambe.connect.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Paramètres applicatifs, lus depuis application.yml et les variables d'environnement. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String frontendUrl, Cors cors, Storage storage, Security security, Mail mail, Bootstrap bootstrap) {

    /** Origines autorisées à appeler l'API depuis un navigateur. */
    public record Cors(List<String> allowedOrigins) {}

    /** Fournisseur de stockage : "local" (développement) ou "supabase" (production). */
    public record Storage(
            String provider, String localPath, String supabaseUrl, String supabaseServiceKey, String supabaseBucket) {}

    public record Security(
            String jwtSecret,
            Duration accessTokenTtl,
            Duration refreshTokenTtl,
            boolean cookieSecure,
            String googleClientId) {}

    public record Mail(boolean enabled, String from) {}

    /** Création unique du premier SUPER_ADMIN au démarrage (jamais par l'interface publique). */
    public record Bootstrap(
            String superAdminEmail, String superAdminPassword, String superAdminFirstNames, String superAdminLastName) {}
}

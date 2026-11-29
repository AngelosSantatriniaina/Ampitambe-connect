package mg.ampitambe.connect.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Paramètres applicatifs, lus depuis application.yml et les variables d'environnement. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Cors cors, Storage storage) {

    /** Origines autorisées à appeler l'API depuis un navigateur. */
    public record Cors(List<String> allowedOrigins) {}

    /** Fournisseur de stockage : "local" (développement) ; "supabase" arrivera en Phase 4. */
    public record Storage(String provider, String localPath) {}
}

package mg.ampitambe.connect.publicsite;

import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints publics, accessibles sans compte. Aucune donnée personnelle ne doit y figurer. */
@RestController
@RequestMapping("/api/v1/public")
public class PublicController {

    private final String applicationName;

    public PublicController(@Value("${spring.application.name}") String applicationName) {
        this.applicationName = applicationName;
    }

    /** Sert au frontend pour vérifier que le serveur répond (et à réveiller le serveur gratuit). */
    @GetMapping("/ping")
    public PingResponse ping() {
        return new PingResponse("ok", applicationName, Instant.now());
    }

    public record PingResponse(String status, String application, Instant time) {}
}

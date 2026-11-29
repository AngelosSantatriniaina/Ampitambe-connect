package mg.ampitambe.connect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Point d'entrée. L'utilisateur en mémoire généré par défaut par Spring Security est exclu :
 * l'authentification sera entièrement fournie par les comptes de la base (Phase 3).
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class AmpitambeConnectApplication {

    public static void main(String[] args) {
        SpringApplication.run(AmpitambeConnectApplication.class, args);
    }
}

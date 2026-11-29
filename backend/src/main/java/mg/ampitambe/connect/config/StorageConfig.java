package mg.ampitambe.connect.config;

import java.io.IOException;
import java.nio.file.Path;
import mg.ampitambe.connect.common.storage.FileStorage;
import mg.ampitambe.connect.common.storage.LocalFileStorage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Choix du fournisseur de stockage par configuration (app.storage.provider).
 * L'implémentation Supabase Storage sera ajoutée en Phase 4, avant les premiers envois de fichiers.
 */
@Configuration
public class StorageConfig {

    @Bean
    @ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
    FileStorage localFileStorage(AppProperties props) throws IOException {
        return new LocalFileStorage(Path.of(props.storage().localPath()));
    }
}

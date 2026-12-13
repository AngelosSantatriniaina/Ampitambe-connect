package mg.ampitambe.connect.config;

import java.io.IOException;
import java.nio.file.Path;
import mg.ampitambe.connect.common.storage.FileStorage;
import mg.ampitambe.connect.common.storage.LocalFileStorage;
import mg.ampitambe.connect.common.storage.SupabaseFileStorage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Choix du fournisseur de stockage par configuration (app.storage.provider = local | supabase). */
@Configuration
public class StorageConfig {

    @Bean
    @ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
    FileStorage localFileStorage(AppProperties props) throws IOException {
        return new LocalFileStorage(Path.of(props.storage().localPath()));
    }

    @Bean
    @ConditionalOnProperty(name = "app.storage.provider", havingValue = "supabase")
    FileStorage supabaseFileStorage(AppProperties props) {
        AppProperties.Storage s = props.storage();
        return new SupabaseFileStorage(s.supabaseUrl(), s.supabaseServiceKey(), s.supabaseBucket());
    }
}

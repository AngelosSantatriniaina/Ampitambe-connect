package mg.ampitambe.connect.common.storage;

import java.io.IOException;
import java.io.InputStream;

/**
 * Abstraction du stockage de fichiers. Le code métier ne connaît que des clés logiques
 * (par exemple {@code cards/{userId}/{uuid}.webp}), jamais une URL d'un fournisseur : changer de
 * fournisseur (Supabase, S3, R2…) ne touche donc ni la base ni le métier.
 */
public interface FileStorage {

    /** Enregistre (ou remplace) le contenu sous la clé donnée. */
    void put(String key, InputStream content, String contentType) throws IOException;

    /** Ouvre le contenu ; l'appelant doit fermer le flux. */
    InputStream open(String key) throws IOException;

    boolean exists(String key);

    /** @return true si le fichier existait et a été supprimé. */
    boolean delete(String key) throws IOException;

    /** Octets utilisés au total, pour la jauge du quota de 1 Go. */
    long usedBytes() throws IOException;
}

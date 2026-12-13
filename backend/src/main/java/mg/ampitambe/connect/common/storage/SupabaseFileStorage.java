package mg.ampitambe.connect.common.storage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Pattern;

/**
 * Stockage dans un bucket PRIVÉ de Supabase Storage, via son API REST. La clé de service reste dans le backend ;
 * aucun fichier n'est jamais servi directement par Supabase : le backend contrôle les droits puis relaie le contenu.
 *
 * <p>Points d'accès utilisés : POST /storage/v1/object/{bucket}/{clé} (envoi, avec x-upsert),
 * GET /storage/v1/object/authenticated/{bucket}/{clé} (lecture), DELETE /storage/v1/object/{bucket}/{clé}.
 */
public class SupabaseFileStorage implements FileStorage {

    private static final Pattern VALID_KEY = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9/_.-]{0,254}$");

    private final String baseUrl;
    private final String serviceKey;
    private final String bucket;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public SupabaseFileStorage(String supabaseUrl, String serviceKey, String bucket) {
        if (supabaseUrl == null || supabaseUrl.isBlank() || serviceKey == null || serviceKey.isBlank()) {
            throw new IllegalStateException("SUPABASE_URL et SUPABASE_SERVICE_KEY sont requis pour le stockage Supabase.");
        }
        this.baseUrl = supabaseUrl.replaceAll("/+$", "") + "/storage/v1";
        this.serviceKey = serviceKey;
        this.bucket = bucket;
    }

    private String validated(String key) {
        if (key == null || !VALID_KEY.matcher(key).matches() || key.contains("..") || key.contains("//")) {
            throw new IllegalArgumentException("Clé de fichier invalide.");
        }
        return key;
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(30))
                .header("apikey", serviceKey)
                .header("Authorization", "Bearer " + serviceKey);
    }

    @Override
    public void put(String key, InputStream content, String contentType) throws IOException {
        byte[] bytes = content.readAllBytes();
        HttpRequest req = request("/object/" + bucket + "/" + validated(key))
                .header("Content-Type", contentType == null ? "application/octet-stream" : contentType)
                .header("x-upsert", "true")
                .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
                .build();
        HttpResponse<String> res = send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            throw new IOException("Envoi Supabase refusé (HTTP " + res.statusCode() + ").");
        }
    }

    @Override
    public InputStream open(String key) throws IOException {
        HttpRequest req = request("/object/authenticated/" + bucket + "/" + validated(key)).GET().build();
        HttpResponse<byte[]> res = send(req, HttpResponse.BodyHandlers.ofByteArray());
        if (res.statusCode() / 100 != 2) {
            throw new IOException("Lecture Supabase impossible (HTTP " + res.statusCode() + ").");
        }
        return new ByteArrayInputStream(res.body());
    }

    @Override
    public boolean exists(String key) {
        try {
            HttpRequest req = request("/object/authenticated/" + bucket + "/" + validated(key))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .build();
            return send(req, HttpResponse.BodyHandlers.discarding()).statusCode() / 100 == 2;
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    public boolean delete(String key) throws IOException {
        HttpRequest req = request("/object/" + bucket + "/" + validated(key)).DELETE().build();
        HttpResponse<String> res = send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 404) {
            return false;
        }
        if (res.statusCode() / 100 != 2) {
            throw new IOException("Suppression Supabase refusée (HTTP " + res.statusCode() + ").");
        }
        return true;
    }

    private <T> HttpResponse<T> send(HttpRequest req, HttpResponse.BodyHandler<T> handler) throws IOException {
        try {
            return http.send(req, handler);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Appel Supabase interrompu.", e);
        }
    }
}

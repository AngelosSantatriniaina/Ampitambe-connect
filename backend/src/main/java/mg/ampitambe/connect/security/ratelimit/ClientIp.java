package mg.ampitambe.connect.security.ratelimit;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Adresse du client. Derrière Render/Vercel, le proxy ajoute X-Forwarded-For : on prend la première valeur.
 * server.forward-headers-strategy est laissé à la plateforme ; cette valeur sert au limiteur et à l'audit, pas à l'authentification.
 */
public final class ClientIp {

    private ClientIp() {}

    public static String of(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}

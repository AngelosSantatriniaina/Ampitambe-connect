package mg.ampitambe.connect.authentication;

import mg.ampitambe.connect.authentication.dto.AuthResponse;

/** Réponse + jeton de rafraîchissement brut : ce dernier part dans un cookie HttpOnly, jamais dans le corps JSON. */
public record AuthResult(AuthResponse response, String refreshToken) {}

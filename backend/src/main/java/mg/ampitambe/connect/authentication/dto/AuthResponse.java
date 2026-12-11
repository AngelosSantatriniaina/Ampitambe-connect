package mg.ampitambe.connect.authentication.dto;

public record AuthResponse(String accessToken, long expiresIn, UserSummary user) {}

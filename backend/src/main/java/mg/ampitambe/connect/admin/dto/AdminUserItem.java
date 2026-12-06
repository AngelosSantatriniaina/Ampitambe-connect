package mg.ampitambe.connect.admin.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminUserItem(
        UUID id, String firstNames, String lastName, String email, String status, List<String> roles, Instant lastLoginAt) {}

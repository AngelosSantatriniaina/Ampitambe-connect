package mg.ampitambe.connect.authentication.dto;

import java.util.List;
import java.util.UUID;

public record UserSummary(
        UUID id,
        String email,
        String firstNames,
        String lastName,
        String status,
        List<String> roles,
        List<String> permissions,
        String rejectionReason) {}

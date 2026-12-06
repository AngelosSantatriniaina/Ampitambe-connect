package mg.ampitambe.connect.admin.dto;

import java.time.Instant;
import java.util.UUID;

public record RegistrationItem(
        UUID verificationId,
        UUID userId,
        String firstNames,
        String lastName,
        String email,
        String phone,
        String university,
        String program,
        String studyLevel,
        String academicYear,
        String studyCity,
        String verificationStatus,
        String rejectionReason,
        Instant submittedAt,
        Instant reviewedAt) {}

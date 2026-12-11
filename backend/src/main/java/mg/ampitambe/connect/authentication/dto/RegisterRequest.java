package mg.ampitambe.connect.authentication.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import mg.ampitambe.connect.member.StudyLevel;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Size(max = 150) String firstNames,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 128) String password,
        @Size(max = 30) @Pattern(regexp = "^[+0-9 ().-]*$") String phone,
        @NotBlank @Size(max = 200) String university,
        @NotBlank @Size(max = 200) String program,
        StudyLevel studyLevel,
        @Size(max = 20) String academicYear,
        @Size(max = 100) String studyCity,
        boolean termsAccepted,
        boolean imageConsent) {}

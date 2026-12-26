package com.admitflow.backend.application;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class ApplicationDtos {

    private ApplicationDtos() {}

    public record SubmitRequest(
            @NotBlank @Size(max = 30) String institutionCode,
            @NotNull UUID courseId,
            @NotBlank @Size(max = 150) String fullName,
            @NotNull @Past LocalDate dateOfBirth,
            @NotBlank @Pattern(regexp = "^\\+?[0-9]{10,15}$") String parentMobile,
            @Size(max = 50) String enquirySource) {}

    /** The access code is shown once; only its hash is stored. */
    public record SubmitResponse(UUID id, String accessCode, String status) {}

    public record DocumentView(
            UUID id, String docType, String fileName, String contentType, int sizeBytes,
            String status, String rejectionReason, OffsetDateTime uploadedAt) {}

    public record ApplicationView(
            UUID id, String status, UUID courseId, String fullName, OffsetDateTime createdAt,
            List<DocumentView> documents) {}

    public record ApplicationSummary(
            UUID id, String fullName, UUID courseId, String status, OffsetDateTime createdAt) {}

    /** decision accepts VERIFIED/VERIFY/APPROVED or REJECTED/REJECT; a reason is required for a rejection. */
    public record ReviewRequest(
            @NotBlank @JsonAlias({"status", "action", "result"}) String decision,
            @Size(max = 1000) @JsonAlias({"rejectionReason", "rejection_reason", "comment"}) String reason) {}
}

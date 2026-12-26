package com.admitflow.backend.application;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "application")
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "institution_id", nullable = false)
    private UUID institutionId;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(name = "parent_mobile", nullable = false, length = 20)
    private String parentMobile;

    @Column(name = "enquiry_source", length = 50)
    private String enquirySource;

    @Column(nullable = false, length = 20)
    private String status = "SUBMITTED";

    @Column(name = "access_code_hash", nullable = false, length = 64)
    private String accessCodeHash;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    protected Application() {}

    public Application(UUID institutionId, UUID courseId, String fullName, LocalDate dateOfBirth,
                       String parentMobile, String enquirySource, String accessCodeHash) {
        this.institutionId = institutionId;
        this.courseId = courseId;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.parentMobile = parentMobile;
        this.enquirySource = enquirySource;
        this.accessCodeHash = accessCodeHash;
    }

    public UUID getId() { return id; }
    public UUID getInstitutionId() { return institutionId; }
    public UUID getCourseId() { return courseId; }
    public String getFullName() { return fullName; }
    public String getStatus() { return status; }
    public String getAccessCodeHash() { return accessCodeHash; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}

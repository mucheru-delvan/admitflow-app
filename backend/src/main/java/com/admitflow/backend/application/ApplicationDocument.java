package com.admitflow.backend.application;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "application_document")
public class ApplicationDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "application_id", nullable = false)
    private UUID applicationId;

    @Column(name = "institution_id", nullable = false)
    private UUID institutionId;

    @Column(name = "doc_type", nullable = false, length = 50)
    private String docType;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private int sizeBytes;

    @Column(nullable = false)
    private byte[] content;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "rejection_reason", columnDefinition = "text")
    private String rejectionReason;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private OffsetDateTime reviewedAt;

    @Column(name = "uploaded_at", nullable = false)
    private OffsetDateTime uploadedAt = OffsetDateTime.now();

    protected ApplicationDocument() {}

    public ApplicationDocument(UUID applicationId, UUID institutionId, String docType, String fileName,
                               String contentType, int sizeBytes, byte[] content) {
        this.applicationId = applicationId;
        this.institutionId = institutionId;
        this.docType = docType;
        this.fileName = fileName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.content = content;
    }

    public void review(String newStatus, String reason, UUID staffId) {
        this.status = newStatus;
        this.rejectionReason = reason;
        this.reviewedBy = staffId;
        this.reviewedAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public String getDocType() { return docType; }
    public String getFileName() { return fileName; }
    public String getContentType() { return contentType; }
    public int getSizeBytes() { return sizeBytes; }
    public byte[] getContent() { return content; }
    public String getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }
    public OffsetDateTime getUploadedAt() { return uploadedAt; }
}

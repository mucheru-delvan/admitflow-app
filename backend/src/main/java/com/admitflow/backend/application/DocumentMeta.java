package com.admitflow.backend.application;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Projection that lists documents without loading the file bytes. */
public interface DocumentMeta {
    UUID getId();
    String getDocType();
    String getFileName();
    String getContentType();
    Integer getSizeBytes();
    String getStatus();
    String getRejectionReason();
    OffsetDateTime getUploadedAt();
}

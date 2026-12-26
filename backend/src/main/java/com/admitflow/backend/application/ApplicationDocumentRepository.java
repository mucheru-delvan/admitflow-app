package com.admitflow.backend.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationDocumentRepository extends JpaRepository<ApplicationDocument, UUID> {

    List<DocumentMeta> findByApplicationIdOrderByUploadedAt(UUID applicationId);

    Optional<ApplicationDocument> findByIdAndApplicationIdAndInstitutionId(
            UUID id, UUID applicationId, UUID institutionId);
}

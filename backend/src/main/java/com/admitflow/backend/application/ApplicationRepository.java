package com.admitflow.backend.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    Optional<Application> findByIdAndInstitutionId(UUID id, UUID institutionId);

    List<Application> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
}

package com.admitflow.backend.enrolment;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrolmentRepository extends JpaRepository<Enrolment, UUID> {
    boolean existsByInstitutionIdAndStudentIdAndSessionId(
        UUID institutionId,
        UUID studentId,
        UUID sessionId
    );
}

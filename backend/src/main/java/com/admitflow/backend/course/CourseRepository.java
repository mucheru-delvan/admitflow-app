package com.admitflow.backend.course;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, UUID> {

    // Every lookup includes the institution, so another institution's record is never returned.
    Optional<Course> findByIdAndInstitutionId(UUID id, UUID institutionId);

    List<Course> findByInstitutionIdOrderByName(UUID institutionId);
}

package com.admitflow.backend.enrolment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.admitflow.backend.enrolment.ApplicationController.ApplicationRequest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
class DuplicateApplicationIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private ApplicationController applicationController;

    @Autowired
    private EnrolmentRepository enrolmentRepository;

    @Test
    void secondApplicationForSameStudentAndSessionIsRejectedWithClearMessage() {
        UUID institutionId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID centreId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        ApplicationRequest request = new ApplicationRequest(
            institutionId, studentId, courseId, centreId, sessionId
        );

        // First submission succeeds (201 Created)
        ResponseEntity<Enrolment> firstResponse = applicationController.submitApplication(request);
        assertThat(firstResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(firstResponse.getBody()).isNotNull();

        // Second submission for same student + session is rejected with a clear message
        assertThatThrownBy(() -> applicationController.submitApplication(request))
            .isInstanceOf(DuplicateApplicationException.class)
            .hasMessage("Duplicate application: this student has already applied for this academic session.");
    }

    @Test
    void databaseUniqueConstraintBlocksDirectDuplicateInsert() {
        UUID institutionId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID centreId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        Enrolment first = new Enrolment();
        first.setInstitutionId(institutionId);
        first.setStudentId(studentId);
        first.setCourseId(courseId);
        first.setCentreId(centreId);
        first.setSessionId(sessionId);
        enrolmentRepository.saveAndFlush(first);

        Enrolment duplicate = new Enrolment();
        duplicate.setInstitutionId(institutionId);
        duplicate.setStudentId(studentId);
        duplicate.setCourseId(courseId);
        duplicate.setCentreId(centreId);
        duplicate.setSessionId(sessionId);

        assertThatThrownBy(() -> enrolmentRepository.saveAndFlush(duplicate))
            .isInstanceOf(DataIntegrityViolationException.class);
    }
}

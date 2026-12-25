package com.admitflow.backend.enrolment;

import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final EnrolmentService enrolmentService;

    public ApplicationController(EnrolmentService enrolmentService) {
        this.enrolmentService = enrolmentService;
    }

    public record ApplicationRequest(
        UUID institutionId,
        UUID studentId,
        UUID courseId,
        UUID centreId,
        UUID sessionId
    ) {}

    @PostMapping
    public ResponseEntity<Enrolment> submitApplication(@RequestBody ApplicationRequest request) {
        Enrolment enrolment = new Enrolment();
        enrolment.setInstitutionId(request.institutionId());
        enrolment.setStudentId(request.studentId());
        enrolment.setCourseId(request.courseId());
        enrolment.setCentreId(request.centreId());
        enrolment.setSessionId(request.sessionId());

        Enrolment saved = enrolmentService.createApplication(enrolment);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @ExceptionHandler(DuplicateApplicationException.class)
    public ResponseEntity<Map<String, String>> handleDuplicate(DuplicateApplicationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(Map.of(
                "error", "DUPLICATE_APPLICATION",
                "message", ex.getMessage()
            ));
    }
}

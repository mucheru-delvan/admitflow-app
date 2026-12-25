package com.admitflow.backend.enrolment;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnrolmentService {

    private static final String DUPLICATE_MESSAGE =
        "Duplicate application: this student has already applied for this academic session.";

    private final EnrolmentRepository enrolmentRepository;

    public EnrolmentService(EnrolmentRepository enrolmentRepository) {
        this.enrolmentRepository = enrolmentRepository;
    }

    @Transactional
    public Enrolment createApplication(Enrolment enrolment) {
        if (enrolmentRepository.existsByInstitutionIdAndStudentIdAndSessionId(
                enrolment.getInstitutionId(),
                enrolment.getStudentId(),
                enrolment.getSessionId())) {
            throw new DuplicateApplicationException(DUPLICATE_MESSAGE);
        }

        try {
            return enrolmentRepository.saveAndFlush(enrolment);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateApplicationException(DUPLICATE_MESSAGE);
        }
    }
}

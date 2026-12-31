package com.admitflow.backend.rules;

import java.time.LocalDate;
import java.time.Period;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * BRD Sec 2, Sec 7.1 (R1), Sec 7.2 (R3-R6):
 * Checks course validity, required applicant fields, minimum age, and duplicate admission prevention.
 */
@Service
public class EligibilityRuleService {

    public static final Set<String> VALID_COURSES = Set.of(
        "JEE 2-Yr (XI)",
        "NEET 2-Yr (XI)",
        "JEE 1-Yr (XII)",
        "NEET 1-Yr (XII)",
        "JEE Repeater",
        "NEET Repeater"
    );

    public record ApplicantCandidate(
        UUID institutionId,
        String fullName,
        LocalDate dateOfBirth,
        String parentMobile,
        String courseName,
        boolean alreadyAdmittedInSession
    ) {}

    public record EligibilityResult(boolean eligible, String reason) {}

    public EligibilityResult evaluate(ApplicantCandidate candidate, LocalDate referenceDate) {
        if (candidate == null || candidate.institutionId() == null) {
            return new EligibilityResult(false, "Institution ID is mandatory (BRD Sec 7.1 R2).");
        }
        if (candidate.fullName() == null || candidate.fullName().isBlank()) {
            return new EligibilityResult(false, "Student full name is required (BRD Sec 7.2 R3).");
        }
        if (candidate.parentMobile() == null || !candidate.parentMobile().matches("\\d{10}")) {
            return new EligibilityResult(false, "Valid 10-digit parent mobile number is required (BRD Sec 7.2 R3).");
        }
        if (candidate.courseName() == null || !VALID_COURSES.contains(candidate.courseName())) {
            return new EligibilityResult(false, "Selected course is not offered by Ascent Academy (BRD Sec 7.1 R1).");
        }
        if (candidate.dateOfBirth() == null || Period.between(candidate.dateOfBirth(), referenceDate).getYears() < 14) {
            return new EligibilityResult(false, "Applicant must be at least 14 years old for Class XI/XII/Repeater courses.");
        }
        if (candidate.alreadyAdmittedInSession()) {
            return new EligibilityResult(false, "Same student cannot be admitted twice in one session (BRD Sec 7.2 R6).");
        }
        return new EligibilityResult(true, "Eligible for admission and ASAT evaluation.");
    }
}

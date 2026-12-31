package com.admitflow.backend.rules;

import com.admitflow.backend.rules.MeritRuleService.RankedApplicant;
import org.springframework.stereotype.Service;

/**
 * BRD Sec 7.4 (R10, R13) & Design Doc Decision Log #7:
 * Deterministic tie-breaking order when two applicants have the same ASAT score:
 * 1. Higher ASAT score (non-null beats AB/null)
 * 2. Higher core subject score (Maths/Biology)
 * 3. Higher Class 10/12 board percentage
 * 4. Older candidate (earlier date of birth)
 * 5. Lexicographical enrolment number (guarantees 100% deterministic ordering)
 */
@Service
public class TieBreakerRuleService {

    public int compare(RankedApplicant a, RankedApplicant b) {
        int scoreA = a.asatScore() != null ? a.asatScore() : -1;
        int scoreB = b.asatScore() != null ? b.asatScore() : -1;
        if (scoreA != scoreB) {
            return Integer.compare(scoreB, scoreA);
        }

        if (a.subjectScore() != b.subjectScore()) {
            return Integer.compare(b.subjectScore(), a.subjectScore());
        }

        if (Double.compare(a.boardPercent(), b.boardPercent()) != 0) {
            return Double.compare(b.boardPercent(), a.boardPercent());
        }

        if (a.dateOfBirth() != null && b.dateOfBirth() != null && !a.dateOfBirth().equals(b.dateOfBirth())) {
            return a.dateOfBirth().compareTo(b.dateOfBirth()); // Earlier DOB = older = ranked higher
        }

        return a.enrolNo().compareTo(b.enrolNo());
    }
}

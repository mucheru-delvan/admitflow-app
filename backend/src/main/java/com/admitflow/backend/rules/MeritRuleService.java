package com.admitflow.backend.rules;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * BRD Sec 7.4 (R10), Sec 11 (Rule 3), Sec 12 (Acceptance 4) & Client Clarification #2 & #4:
 * - Merit score equals ASAT score (0-240); students without ASAT (null/AB) are placed in the lowest batch.
 * - Top 60 students per course and centre -> Star batch.
 * - Remaining students -> Regular batches (R1, R2, ...) with max capacity 120 per batch.
 */
@Service
public class MeritRuleService {

    public static final int STAR_BATCH_CAPACITY = 60;
    public static final int REGULAR_BATCH_CAPACITY = 120;

    public record RankedApplicant(
        String enrolNo,
        String studentName,
        Integer asatScore, // null when AB / absent
        int subjectScore,
        double boardPercent,
        java.time.LocalDate dateOfBirth
    ) {}

    public record BatchAssignment(String enrolNo, String batchName, int meritRank) {}

    public int computeMeritScore(Integer asatScore) {
        if (asatScore == null) {
            return -1; // Placed after all scored applicants into the lowest batch
        }
        if (asatScore < 0 || asatScore > 240) {
            throw new IllegalArgumentException("ASAT score must be between 0 and 240.");
        }
        return asatScore;
    }

    public List<BatchAssignment> allocateBatches(
        List<RankedApplicant> applicants,
        TieBreakerRuleService tieBreaker
    ) {
        List<RankedApplicant> sorted = new ArrayList<>(applicants);
        sorted.sort(tieBreaker::compare);

        List<BatchAssignment> assignments = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            RankedApplicant student = sorted.get(i);
            int rank = i + 1;
            String batchName;
            if (student.asatScore() == null) {
                int regularIndex = Math.max(1, ((i - STAR_BATCH_CAPACITY) / REGULAR_BATCH_CAPACITY) + 1);
                batchName = "R" + regularIndex;
            } else if (i < STAR_BATCH_CAPACITY) {
                batchName = "Star";
            } else {
                int regularIndex = ((i - STAR_BATCH_CAPACITY) / REGULAR_BATCH_CAPACITY) + 1;
                batchName = "R" + regularIndex;
            }
            assignments.add(new BatchAssignment(student.enrolNo(), batchName, rank));
        }
        return assignments;
    }
}

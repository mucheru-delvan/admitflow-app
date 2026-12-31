package com.admitflow.backend.rules;

import org.springframework.stereotype.Service;

/**
 * BRD Sec 7.3 (R7-R9), Sec 11 (Rules 1-2), Sec 12 (Acceptance 2-3) & Client Clarification #1 & #3:
 * - ASAT (out of 240): >=210 -> 50%, 180-209 -> 30%, 150-179 -> 15%, <150 -> 0%.
 * - Sibling discount (+10%) stacks with ASAT scholarship, capped at 60% of tuition fee.
 * - Registration fee (Rs 5,000) is excluded from scholarship.
 * - Special / Staff-ward exceptions require Director approval + recorded reason.
 */
@Service
public class ScholarshipRuleService {

    public static final int REGISTRATION_FEE = 5_000;
    public static final int MAX_COMBINED_PERCENT = 60;
    public static final int SIBLING_BONUS_PERCENT = 10;

    public enum ScholarshipType {
        ASAT_MERIT,
        SIBLING,
        STAFF_WARD,
        SPECIAL_EXCEPTION
    }

    public record ScholarshipResult(
        int appliedPercent,
        int tuitionDiscountAmount,
        int netPayableTuition,
        int registrationFeePayable,
        boolean directorApprovalRequired
    ) {}

    public int calculateAsatSlabPercent(Integer asatScore) {
        if (asatScore == null || asatScore < 150) {
            return 0;
        }
        if (asatScore >= 210) {
            return 50;
        }
        if (asatScore >= 180) {
            return 30;
        }
        return 15;
    }

    public ScholarshipResult calculateScholarship(
        int tuitionFee,
        Integer asatScore,
        boolean hasSibling,
        ScholarshipType type,
        Integer overridePercent,
        boolean directorApproved,
        String approvalReason
    ) {
        if (type == ScholarshipType.STAFF_WARD || type == ScholarshipType.SPECIAL_EXCEPTION) {
            if (!directorApproved || approvalReason == null || approvalReason.isBlank()) {
                throw new IllegalArgumentException(
                    "Staff-ward and special scholarships require Director approval and a recorded reason (BRD Sec 7.3 R8)."
                );
            }
            int pct = Math.min(overridePercent != null ? overridePercent : 0, MAX_COMBINED_PERCENT);
            int discount = (tuitionFee * pct) / 100;
            return new ScholarshipResult(pct, discount, tuitionFee - discount, REGISTRATION_FEE, true);
        }

        int basePercent = calculateAsatSlabPercent(asatScore);
        int combinedPercent = hasSibling ? basePercent + SIBLING_BONUS_PERCENT : basePercent;
        int finalPercent = Math.min(combinedPercent, MAX_COMBINED_PERCENT);

        int discount = (tuitionFee * finalPercent) / 100;
        return new ScholarshipResult(
            finalPercent,
            discount,
            tuitionFee - discount,
            REGISTRATION_FEE,
            false
        );
    }
}

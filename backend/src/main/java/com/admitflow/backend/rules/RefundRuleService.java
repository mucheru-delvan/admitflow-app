package com.admitflow.backend.rules;

import org.springframework.stereotype.Service;

/**
 * BRD Sec 7.5 (R17), Sec 11 (Rule 5), Sec 12 (Acceptance 5):
 * - Refund = Tuition Paid - (Pro-rata share of course already run by month) - Registration Fee (Rs 5,000).
 * - No refund after half of the course duration has elapsed.
 * - Requires Director approval.
 */
@Service
public class RefundRuleService {

    public static final int REGISTRATION_FEE = 5_000;

    public record RefundResult(
        boolean eligibleForRefund,
        int refundableAmount,
        String reason
    ) {}

    public RefundResult calculateRefund(
        int netTuitionFee,
        int tuitionPaid,
        int totalCourseMonths,
        int monthsElapsed,
        boolean directorApproved
    ) {
        if (!directorApproved) {
            throw new IllegalArgumentException("Withdrawal refund requires Director approval (BRD Sec 7.5 R17).");
        }
        if (monthsElapsed > (totalCourseMonths / 2)) {
            return new RefundResult(
                false,
                0,
                "No refund allowed after half of the course duration has elapsed (BRD Sec 11 Rule 5)."
            );
        }

        int proRataUsed = (netTuitionFee * monthsElapsed) / totalCourseMonths;
        int rawRefund = tuitionPaid - proRataUsed - REGISTRATION_FEE;
        int finalRefund = Math.max(0, rawRefund);

        return new RefundResult(
            finalRefund > 0,
            finalRefund,
            "Pro-rata withdrawal refund calculated after deducting course months run and Rs 5,000 registration fee."
        );
    }
}

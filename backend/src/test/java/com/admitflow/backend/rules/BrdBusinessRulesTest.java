package com.admitflow.backend.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.admitflow.backend.rules.CategorySeatRuleService.Category;
import com.admitflow.backend.rules.EligibilityRuleService.ApplicantCandidate;
import com.admitflow.backend.rules.EligibilityRuleService.EligibilityResult;
import com.admitflow.backend.rules.MeritRuleService.BatchAssignment;
import com.admitflow.backend.rules.MeritRuleService.RankedApplicant;
import com.admitflow.backend.rules.RefundRuleService.RefundResult;
import com.admitflow.backend.rules.ScholarshipRuleService.ScholarshipResult;
import com.admitflow.backend.rules.ScholarshipRuleService.ScholarshipType;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BrdBusinessRulesTest {

    private final EligibilityRuleService eligibilityService = new EligibilityRuleService();
    private final ScholarshipRuleService scholarshipService = new ScholarshipRuleService();
    private final TieBreakerRuleService tieBreakerService = new TieBreakerRuleService();
    private final MeritRuleService meritService = new MeritRuleService();
    private final CategorySeatRuleService categorySeatService = new CategorySeatRuleService();
    private final RefundRuleService refundService = new RefundRuleService();

    @Test
    @DisplayName("Rule 1 (Eligibility): Valid JEE 2-Yr (XI) applicant passes while duplicate admission is rejected")
    void eligibilityRuleAcceptsValidApplicantAndBlocksDuplicateSessionAdmission() {
        UUID institutionId = UUID.randomUUID();
        LocalDate admissionDate = LocalDate.of(2026, 4, 15);

        ApplicantCandidate validApplicant = new ApplicantCandidate(
            institutionId,
            "Aarav Sharma",
            LocalDate.of(2010, 5, 12),
            "9876543210",
            "JEE 2-Yr (XI)",
            false
        );
        EligibilityResult validResult = eligibilityService.evaluate(validApplicant, admissionDate);
        assertThat(validResult.eligible()).isTrue();

        ApplicantCandidate duplicateApplicant = new ApplicantCandidate(
            institutionId,
            "Aarav Sharma",
            LocalDate.of(2010, 5, 12),
            "9876543210",
            "JEE 2-Yr (XI)",
            true
        );
        EligibilityResult duplicateResult = eligibilityService.evaluate(duplicateApplicant, admissionDate);
        assertThat(duplicateResult.eligible()).isFalse();
        assertThat(duplicateResult.reason()).contains("twice in one session");
    }

    @Test
    @DisplayName("Rule 2 (Scholarship): ASAT slabs (50%/30%/15%/0%), Sibling 60% cap, and tuition-only discount")
    void scholarshipRuleAppliesSlabsSiblingCapAndExcludesRegistrationFee() {
        int jeeTwoYearTuition = 285_000; // From ASCENT_enrolments_2026_27.xlsx

        // ASAT 215 -> 50% slab + 10% sibling = 60% (max cap) on Rs 2,85,000 = Rs 1,71,000 discount
        ScholarshipResult topWithSibling = scholarshipService.calculateScholarship(
            jeeTwoYearTuition, 215, true, ScholarshipType.ASAT_MERIT, null, false, null
        );
        assertThat(topWithSibling.appliedPercent()).isEqualTo(60);
        assertThat(topWithSibling.tuitionDiscountAmount()).isEqualTo(171_000);
        assertThat(topWithSibling.netPayableTuition()).isEqualTo(114_000);
        assertThat(topWithSibling.registrationFeePayable()).isEqualTo(5_000);

        // ASAT 192 -> 30% slab on Rs 2,85,000 = Rs 85,500 discount
        ScholarshipResult midSlab = scholarshipService.calculateScholarship(
            jeeTwoYearTuition, 192, false, ScholarshipType.ASAT_MERIT, null, false, null
        );
        assertThat(midSlab.appliedPercent()).isEqualTo(30);
        assertThat(midSlab.tuitionDiscountAmount()).isEqualTo(85_500);

        // ASAT 160 -> 15% slab; ASAT 120 -> 0% slab
        assertThat(scholarshipService.calculateAsatSlabPercent(160)).isEqualTo(15);
        assertThat(scholarshipService.calculateAsatSlabPercent(120)).isEqualTo(0);

        // Staff-ward scholarship without Director approval throws exception
        assertThatThrownBy(() -> scholarshipService.calculateScholarship(
            jeeTwoYearTuition, null, false, ScholarshipType.STAFF_WARD, 50, false, null
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Rule 3 (Merit & Batching): Top 60 go to Star batch, 61st goes to R1, AB placed in lowest batch")
    void meritFormulaPlacesTop60InStarBatchAndOverflowOrAbsentInRegularBatch() {
        List<RankedApplicant> candidates = new ArrayList<>();
        // Create 60 high scorers (scores 240 down to 181)
        for (int i = 0; i < 60; i++) {
            candidates.add(new RankedApplicant(
                String.format("ASC26%03d", i + 1),
                "Top Student " + (i + 1),
                240 - i,
                80,
                92.0,
                LocalDate.of(2010, 1, 10)
            ));
        }
        // 61st scored candidate (score 175) -> should go to R1
        candidates.add(new RankedApplicant(
            "ASC26061", "Regular Student", 175, 70, 88.0, LocalDate.of(2010, 3, 15)
        ));
        // Absent candidate (null ASAT score, like AB rows in Excel) -> placed last in R1
        candidates.add(new RankedApplicant(
            "ASC26062", "Absent Student", null, 0, 85.0, LocalDate.of(2010, 4, 20)
        ));

        List<BatchAssignment> result = meritService.allocateBatches(candidates, tieBreakerService);

        assertThat(result.get(0).batchName()).isEqualTo("Star");
        assertThat(result.get(59).batchName()).isEqualTo("Star");
        assertThat(result.get(60).enrolNo()).isEqualTo("ASC26061");
        assertThat(result.get(60).batchName()).isEqualTo("R1");
        assertThat(result.get(61).enrolNo()).isEqualTo("ASC26062");
        assertThat(result.get(61).batchName()).isEqualTo("R1");
    }

    @Test
    @DisplayName("Rule 4 (Tie-Breaking): Equal ASAT scores break ties by subject marks, board %, then older DOB")
    void tieBreakerResolvesEqualAsatScoresDeterministically() {
        RankedApplicant lowerMaths = new RankedApplicant(
            "ASC26101", "Student A", 190, 72, 95.0, LocalDate.of(2010, 2, 1)
        );
        RankedApplicant higherMaths = new RankedApplicant(
            "ASC26102", "Student B", 190, 85, 89.0, LocalDate.of(2010, 6, 1)
        );
        RankedApplicant sameMathsOlderDob = new RankedApplicant(
            "ASC26103", "Student C", 190, 85, 89.0, LocalDate.of(2009, 11, 15)
        );

        List<RankedApplicant> sorted = new ArrayList<>(List.of(lowerMaths, higherMaths, sameMathsOlderDob));
        sorted.sort(tieBreakerService::compare);

        assertThat(sorted.get(0).enrolNo()).isEqualTo("ASC26103"); // 190 ASAT, 85 Maths, 89%, older DOB
        assertThat(sorted.get(1).enrolNo()).isEqualTo("ASC26102"); // 190 ASAT, 85 Maths, 89%, younger DOB
        assertThat(sorted.get(2).enrolNo()).isEqualTo("ASC26101"); // 190 ASAT, 72 Maths
    }

      @Test
    @DisplayName("Rule 5 (Category Seats): 180 seats split into General (91), OBC (48), SC (27), ST (14)")
    void categorySeatMatrixAllocatesSeatsByQuotaAndChecksAvailability() {
        int totalBatchSeats = 180; // Star (60) + R1 (120)
        Map<Category, Integer> matrix = categorySeatService.calculateSeatMatrix(totalBatchSeats);

        assertThat(matrix.get(Category.GENERAL)).isEqualTo(91);
        assertThat(matrix.get(Category.OBC)).isEqualTo(48);
        assertThat(matrix.get(Category.SC)).isEqualTo(27);
        assertThat(matrix.get(Category.ST)).isEqualTo(14);

        Map<Category, Integer> filled = Map.of(Category.ST, 14, Category.GENERAL, 40);
        assertThat(categorySeatService.canAllocateSeat(Category.ST, filled, totalBatchSeats)).isFalse();
        assertThat(categorySeatService.canAllocateSeat(Category.GENERAL, filled, totalBatchSeats)).isTrue();
    }


    @Test
    @DisplayName("Rule 6 (Refunds): Pro-rata refund before half course duration and zero refund after midpoint")
    void refundRuleCalculatesProRataRefundAndBlocksAfterHalfDuration() {
        // 12-month course (Rs 1,20,000 net tuition), Rs 80,000 paid, withdraws after 3 months
        // Pro-rata used = (120,000 * 3) / 12 = 30,000 -> Refund = 80,000 - 30,000 - 5,000 = 45,000
        RefundResult earlyWithdrawal = refundService.calculateRefund(
            120_000, 80_000, 12, 3, true
        );
        assertThat(earlyWithdrawal.eligibleForRefund()).isTrue();
        assertThat(earlyWithdrawal.refundableAmount()).isEqualTo(45_000);

        // Withdraws after 7 months (> half of 12 months) -> No refund
        RefundResult lateWithdrawal = refundService.calculateRefund(
            120_000, 120_000, 12, 7, true
        );
        assertThat(lateWithdrawal.eligibleForRefund()).isFalse();
        assertThat(lateWithdrawal.refundableAmount()).isEqualTo(0);
    }
}

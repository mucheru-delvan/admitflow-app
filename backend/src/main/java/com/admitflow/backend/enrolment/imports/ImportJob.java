package com.admitflow.backend.enrolment.imports;

import java.io.ByteArrayInputStream;
import java.util.*;
import org.slf4j.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class ImportJob {
    private static final Logger log = LoggerFactory.getLogger(ImportJob.class);
    private final JdbcTemplate db;

    public ImportJob(JdbcTemplate db) { this.db = db; }

    @Async
    public void run(UUID jobId, UUID institutionId, byte[] file) {
        try {
            var rows = XlsxReader.read(new ByteArrayInputStream(file));
            // ON CONFLICT makes the check and the insert one step, so two runs at once are also safe.
            var report = Importer.run(rows, (raw, c) -> db.update("""
                    INSERT INTO imported_enrolment (institution_id, enrol_no, student_name, gender, dob, course,
                      board, asat_score, scholarship, course_fee, fee_plan, fee_paid, batch, status,
                      parent_mobile, stay, home_state)
                    VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                    ON CONFLICT (institution_id, enrol_no) DO NOTHING""",
                    institutionId, c.enrolNo(), raw.get("STUDENT_NAME"), raw.get("GENDER"), c.dob(),
                    raw.get("COURSE"), raw.get("BOARD"), raw.get("ASAT_SCORE"), raw.get("SCHOLARSHIP"),
                    raw.get("COURSE_FEE"), raw.get("FEE_PLAN"), raw.get("FEE_PAID"), raw.get("BATCH"),
                    raw.get("STATUS"), c.mobile(), raw.get("STAY"), raw.get("HOME_STATE")) == 1);
            db.batchUpdate("INSERT INTO import_row (job_id, row_no, enrol_no, outcome, reason) VALUES (?,?,?,?,?)",
                    report.stream().map(l -> new Object[] {jobId, l.row(), l.enrolNo(), l.outcome().name(), l.reason()})
                            .toList());
            db.update("UPDATE import_job SET status = 'DONE', finished_at = now() WHERE id = ?", jobId);
        } catch (Exception e) {
            // Only the exception type: database messages can contain personal data.
            log.error("Import {} failed: {}", jobId, e.getClass().getSimpleName());
            db.update("UPDATE import_job SET status = 'FAILED', finished_at = now() WHERE id = ?", jobId);
        }
    }
}

package com.admitflow.backend.enrolment.imports;

import java.io.IOException;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/imports/applications")
@PreAuthorize("hasRole('ADMIN')")
public class ImportController {
    private final JdbcTemplate db;
    private final ImportJob job;
    private final CurrentInstitution institution;

    public ImportController(JdbcTemplate db, ImportJob job, CurrentInstitution institution) {
        this.db = db;
        this.job = job;
        this.institution = institution;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> start(@RequestParam("file") MultipartFile file, Authentication user) throws IOException {
        UUID id = UUID.randomUUID();
        UUID inst = institution.id(user);
        byte[] bytes = file.getBytes();
        db.update("INSERT INTO import_job (id, institution_id, status) VALUES (?,?,'RUNNING')", id, inst);
        job.run(id, inst, bytes);
        return Map.of("jobId", id, "status", "RUNNING");
    }

    @GetMapping("/{id}")
    public Map<String, Object> report(@PathVariable UUID id, Authentication user) {
        var found = db.queryForList("SELECT status FROM import_job WHERE id = ? AND institution_id = ?",
                id, institution.id(user));
        if (found.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var rows = db.queryForList(
                "SELECT row_no, enrol_no, outcome, reason FROM import_row WHERE job_id = ? ORDER BY row_no", id);
        return Map.of("status", found.get(0).get("status"), "total", rows.size(), "rows", rows);
    }
}

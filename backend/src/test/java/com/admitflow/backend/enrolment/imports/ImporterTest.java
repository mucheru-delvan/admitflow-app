package com.admitflow.backend.enrolment.imports;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class ImporterTest {
    // Invented data only.
    private final Map<String, String> row = Map.of("ENROL_NO", "TST00001", "STUDENT_NAME", "Test Student",
            "COURSE", "JEE Repeater", "STATUS", "Admitted", "DOB", "5-Mar-2008",
            "PARENT_MOBILE", "+91 90000 00000", "ASAT_SCORE", "182", "SCHOLARSHIP", "30%",
            "FEE_PLAN", "One shot", "FEE_PAID", "1000 (cheque)");

    @Test void secondRunSkipsAndRepeatIsRejected() {
        Set<String> saved = new HashSet<>();
        Importer.Store store = (raw, c) -> saved.add(c.enrolNo());
        var first = Importer.run(List.of(row, row), store);
        var second = Importer.run(List.of(row, row), store);
        assertEquals(Importer.Outcome.LOADED, first.get(0).outcome());
        assertEquals(Importer.Outcome.REJECTED, first.get(1).outcome());
        assertEquals(Importer.Outcome.SKIPPED, second.get(0).outcome());
        assertEquals(1, saved.size());
    }
}

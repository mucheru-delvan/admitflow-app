package com.admitflow.backend.enrolment.imports;

import java.util.*;

/** The import loop. It does not know about Spring or the database. */
public final class Importer {
    public enum Outcome { LOADED, SKIPPED, REJECTED }
    public record Line(int row, String enrolNo, Outcome outcome, String reason) {}
    public interface Store {
        /** Inserts the row. Returns false if this enrolment number is already there. */
        boolean insertIfAbsent(Map<String, String> raw, RowChecker.Result clean);
    }

    public static List<Line> run(List<Map<String, String>> rows, Store store) {
        List<Line> report = new ArrayList<>();
        Map<String, Integer> seen = new HashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            int rowNo = i + 2; // row 1 is the header
            var c = RowChecker.check(rows.get(i));
            Integer first = c.enrolNo().isEmpty() ? null : seen.putIfAbsent(c.enrolNo(), rowNo);
            if (first != null) {
                String why = rows.get(first - 2).equals(rows.get(i)) ? "exact repeat of row " : "same ENROL_NO as row ";
                report.add(new Line(rowNo, c.enrolNo(), Outcome.REJECTED, why + first));
            } else if (!c.errors().isEmpty()) {
                report.add(new Line(rowNo, c.enrolNo(), Outcome.REJECTED, String.join("; ", c.errors())));
            } else if (store.insertIfAbsent(rows.get(i), c)) {
                report.add(new Line(rowNo, c.enrolNo(), Outcome.LOADED, String.join("; ", c.warnings())));
            } else {
                report.add(new Line(rowNo, c.enrolNo(), Outcome.SKIPPED, "already loaded"));
            }
        }
        return report;
    }
}

package com.admitflow.backend.enrolment.imports;

import java.time.LocalDate;
import java.time.format.*;
import java.util.*;

/** Validates and cleans one row. Errors reject it; warnings load it but flag it for the client. */
public final class RowChecker {
    public record Result(String enrolNo, LocalDate dob, String mobile, List<String> errors, List<String> warnings) {}

    private static final Set<String> COURSES = Set.of("JEE 2-Yr (XI)", "JEE 1-Yr (XII)", "JEE Repeater",
            "NEET 2-Yr (XI)", "NEET 1-Yr (XII)", "NEET Repeater");
    private static final Set<String> STATUSES = Set.of("Enquiry", "Test given", "Admitted", "Withdrawn",
            "Refund asked", "Dropped");
    private static final List<DateTimeFormatter> DATES = List.of("dd.MM.uuuu", "dd/MM/uuuu", "dd-MM-uuuu",
                    "uuuu-MM-dd", "d-MMM-uuuu").stream()
            .map(p -> new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(p)
                    .toFormatter(Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT))
            .toList();

    public static Result check(Map<String, String> r) {
        List<String> errors = new ArrayList<>(), warnings = new ArrayList<>();
        String enrol = get(r, "ENROL_NO");
        if (enrol.isEmpty()) errors.add("ENROL_NO missing");
        if (get(r, "STUDENT_NAME").isEmpty()) errors.add("name missing");
        if (!COURSES.contains(get(r, "COURSE"))) errors.add("unknown course");
        if (!STATUSES.contains(get(r, "STATUS"))) errors.add("unknown status");
        LocalDate dob = date(get(r, "DOB"));
        if (dob == null) errors.add("date of birth unreadable");
        String mobile = mobile(get(r, "PARENT_MOBILE"));
        if (mobile == null) errors.add("parent mobile invalid");

        Integer score = null;
        String s = get(r, "ASAT_SCORE");
        if (s.matches("\\d{1,3}") && Integer.parseInt(s) <= 240) score = Integer.parseInt(s);
        else if (s.isEmpty() || s.equalsIgnoreCase("AB") || s.equalsIgnoreCase("absent")) warnings.add("no ASAT score");
        else errors.add("ASAT score invalid");

        String sch = get(r, "SCHOLARSHIP");
        String slab = score == null ? "" : score >= 210 ? "50%" : score >= 180 ? "30%" : score >= 150 ? "15%" : "";
        if (sch.equals("25")) warnings.add("scholarship '25' unclear");
        else if (sch.equals("40%") || sch.startsWith("Sibling") || sch.equals("Staff ward"))
            warnings.add("exception scholarship needs director approval");
        else if (!sch.equals(slab)) warnings.add("scholarship does not match score slab");

        String plan = get(r, "FEE_PLAN");
        if (plan.equals("Monthly") || plan.equals("EMI")) warnings.add("fee plan " + plan + " to be agreed");
        else if (!Set.of("One shot", "2 Inst", "3 Inst", "3 instalments").contains(plan))
            warnings.add("unknown fee plan");

        String paid = get(r, "FEE_PAID").replace("(cheque)", "").trim();
        if (!paid.matches("\\d{1,7}")) errors.add("fee paid is not a number");
        else if (paid.equals("0") && get(r, "STATUS").equals("Admitted")) warnings.add("admitted but nothing paid");

        return new Result(enrol, dob, mobile, errors, warnings);
    }
    static String get(Map<String, String> r, String key) { return r.getOrDefault(key, "").trim(); }

    static LocalDate date(String s) {
        for (DateTimeFormatter f : DATES) {
            try { return LocalDate.parse(s, f); } catch (DateTimeParseException ignored) { }
        }
        return null;
    }
    static String mobile(String s) {
        String d = s.replaceAll("[\\s+-]", "");
        if (d.length() == 12 && d.startsWith("91")) d = d.substring(2);
        if (d.length() == 11 && d.startsWith("0")) d = d.substring(1);
        return d.matches("[6-9]\\d{9}") ? d : null;
    }
}

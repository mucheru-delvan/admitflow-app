package com.admitflow.backend.config;

import com.admitflow.backend.course.Course;
import com.admitflow.backend.course.CourseRepository;
import com.admitflow.backend.institution.Institution;
import com.admitflow.backend.institution.InstitutionRepository;
import com.admitflow.backend.staff.Staff;
import com.admitflow.backend.staff.StaffRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates one institution, six courses and one invented test login per role.
 * Off by default. Turn on with APP_SEED_DEMO_DATA=true (and APP_SEED_PASSWORD to choose the password).
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private static final List<String> COURSES = List.of(
            "JEE 2-Yr (XI)", "NEET 2-Yr (XI)", "JEE 1-Yr (XII)",
            "NEET 1-Yr (XII)", "JEE Repeater", "NEET Repeater");

    private static final List<String> ROLES = List.of(
            "ADMINISTRATOR", "COUNSELLOR", "ACADEMIC", "ACCOUNTS", "DIRECTOR");

    private final InstitutionRepository institutions;
    private final CourseRepository courses;
    private final StaffRepository staffRepository;
    private final PasswordEncoder encoder;
    private final String password;

    public DemoDataSeeder(InstitutionRepository institutions, CourseRepository courses,
                          StaffRepository staffRepository, PasswordEncoder encoder,
                          @Value("${app.seed-password:demo-password}") String password) {
        this.institutions = institutions;
        this.courses = courses;
        this.staffRepository = staffRepository;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (institutions.findByCode("ASCENT").isPresent()) {
            return;
        }
        Institution institution = institutions.save(new Institution("ASCENT", "Ascent Academy"));
        COURSES.forEach(name -> courses.save(new Course(institution.getId(), name)));
        for (String role : ROLES) {
            String lower = role.toLowerCase();
            staffRepository.save(new Staff(institution.getId(), "Demo " + lower,
                    lower + "@ascent.test", encoder.encode(password), role));
        }
        log.info("Demo data created: 1 institution, {} courses, {} staff logins", COURSES.size(), ROLES.size());
    }
}

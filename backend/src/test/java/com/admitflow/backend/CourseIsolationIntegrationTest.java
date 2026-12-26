package com.admitflow.backend;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.admitflow.backend.course.Course;
import com.admitflow.backend.course.CourseRepository;
import com.admitflow.backend.institution.Institution;
import com.admitflow.backend.institution.InstitutionRepository;
import com.admitflow.backend.staff.Staff;
import com.admitflow.backend.staff.StaffRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CourseIsolationIntegrationTest {

    private static final String PASSWORD = "test-password";

    @Autowired MockMvc mvc;
    @Autowired InstitutionRepository institutions;
    @Autowired CourseRepository courses;
    @Autowired StaffRepository staffRepository;
    @Autowired PasswordEncoder encoder;

    Course courseA;
    Course courseB;
    String emailA;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Institution a = institutions.save(new Institution("A-" + suffix, "Institution A"));
        Institution b = institutions.save(new Institution("B-" + suffix, "Institution B"));
        courseA = courses.save(new Course(a.getId(), "JEE 2-Yr"));
        courseB = courses.save(new Course(b.getId(), "NEET 2-Yr"));
        emailA = "staff-" + suffix + "@a.test";
        staffRepository.save(new Staff(a.getId(), "Staff A", emailA, encoder.encode(PASSWORD), "COUNSELLOR"));
    }

    @Test
    void staffCanReadTheirOwnInstitutionsCourse() throws Exception {
        mvc.perform(get("/api/courses/" + courseA.getId()).with(httpBasic(emailA, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("JEE 2-Yr"));
    }

    @Test
    void anotherInstitutionsCourseReturnsNotFound() throws Exception {
        mvc.perform(get("/api/courses/" + courseB.getId()).with(httpBasic(emailA, PASSWORD)))
                .andExpect(status().isNotFound());
    }

    @Test
    void listShowsOnlyOwnInstitutionsCourses() throws Exception {
        mvc.perform(get("/api/courses").with(httpBasic(emailA, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("JEE 2-Yr"));
    }

    @Test
    void requestWithoutLoginIsRejected() throws Exception {
        mvc.perform(get("/api/courses")).andExpect(status().isUnauthorized());
    }
}

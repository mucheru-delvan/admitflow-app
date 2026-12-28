package com.admitflow.backend.course;

import com.admitflow.backend.institution.Institution;
import com.admitflow.backend.institution.InstitutionRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Lets the public application form show the course list of one institution. */
@RestController
@RequestMapping("/api/v1/institutions")
public class PublicCourseController {

    public record CourseOption(UUID id, String name) {}

    private final InstitutionRepository institutions;
    private final CourseRepository courses;

    public PublicCourseController(InstitutionRepository institutions, CourseRepository courses) {
        this.institutions = institutions;
        this.courses = courses;
    }

    @GetMapping("/{code}/courses")
    public List<CourseOption> courses(@PathVariable String code) {
        Institution institution = institutions.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "NOT_FOUND"));
        return courses.findByInstitutionIdOrderByName(institution.getId()).stream()
                .map(c -> new CourseOption(c.getId(), c.getName()))
                .toList();
    }
}

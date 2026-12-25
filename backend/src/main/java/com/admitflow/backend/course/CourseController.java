package com.admitflow.backend.course;

import com.admitflow.backend.staff.StaffPrincipal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    public record CourseResponse(UUID id, String name) {}

    private final CourseRepository courses;

    public CourseController(CourseRepository courses) {
        this.courses = courses;
    }

    @GetMapping
    public List<CourseResponse> list(@AuthenticationPrincipal StaffPrincipal staff) {
        return courses.findByInstitutionIdOrderByName(staff.getInstitutionId()).stream()
                .map(c -> new CourseResponse(c.getId(), c.getName()))
                .toList();
    }

    @GetMapping("/{id}")
    public CourseResponse get(@PathVariable UUID id, @AuthenticationPrincipal StaffPrincipal staff) {
        return courses.findByIdAndInstitutionId(id, staff.getInstitutionId())
                .map(c -> new CourseResponse(c.getId(), c.getName()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
    }
}

package com.admitflow.backend.course;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "course")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "institution_id", nullable = false)
    private UUID institutionId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    protected Course() {}

    public Course(UUID institutionId, String name) {
        this.institutionId = institutionId;
        this.name = name;
    }

    public UUID getId() { return id; }
    public UUID getInstitutionId() { return institutionId; }
    public String getName() { return name; }
}

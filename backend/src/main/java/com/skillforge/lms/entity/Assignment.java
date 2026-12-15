package com.skillforge.lms.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "assignments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Assignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String checklist;

    /** Стартовый код для автопроверяемых заданий. */
    @Column(name = "starter_code", columnDefinition = "TEXT")
    private String starterCode;

    @Builder.Default
    private Integer maxXp = 100;

    private OffsetDateTime deadline;
}

package com.skillforge.lms.entity;

import jakarta.persistence.*;
import lombok.*;

/** Запись студента на курс. Без неё студент не видит задания курса и не может сдавать. */
@Entity
@Table(name = "course_enrollments",
        uniqueConstraints = @UniqueConstraint(name = "uk_course_enrollment", columnNames = {"course_id", "student_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseEnrollment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;
}

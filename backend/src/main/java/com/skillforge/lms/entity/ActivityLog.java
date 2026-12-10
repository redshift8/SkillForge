package com.skillforge.lms.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Entity
@Table(name = "activity_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String activityType;

    @Column(columnDefinition = "TEXT")
    private String details;

    @Builder.Default
    private OffsetDateTime createdAt = OffsetDateTime.now(ZoneId.of("Asia/Almaty"));
}

package com.skillforge.lms.repository;

import com.skillforge.lms.entity.Quest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface QuestRepository extends JpaRepository<Quest, Long> {
    @Query("SELECT q FROM Quest q WHERE UPPER(q.type) LIKE '%SUBMISSION%' OR UPPER(q.type) LIKE '%ASSIGNMENT%' OR UPPER(q.type) LIKE '%LAB%'")
    List<Quest> findSubmissionTrackingQuests();
}

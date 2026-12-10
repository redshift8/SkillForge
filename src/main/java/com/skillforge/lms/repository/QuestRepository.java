package com.skillforge.lms.repository;
import com.skillforge.lms.entity.Quest;
import org.springframework.data.jpa.repository.JpaRepository;
public interface QuestRepository extends JpaRepository<Quest, Long> { }

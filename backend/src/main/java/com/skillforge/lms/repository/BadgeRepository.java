package com.skillforge.lms.repository;
import com.skillforge.lms.entity.Badge;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BadgeRepository extends JpaRepository<Badge, Long> { }

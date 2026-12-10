package com.skillforge.lms.repository;
import com.skillforge.lms.entity.ActivityLog;
import com.skillforge.lms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    List<ActivityLog> findTop10ByUserOrderByCreatedAtDesc(User user);
    List<ActivityLog> findByUserOrderByCreatedAtDesc(User user);
}

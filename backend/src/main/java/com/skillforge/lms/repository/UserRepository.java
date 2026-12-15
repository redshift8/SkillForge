package com.skillforge.lms.repository;
import com.skillforge.lms.entity.User;
import com.skillforge.lms.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;
import java.util.Optional;
public interface UserRepository extends JpaRepository<User, Long> {
    @EntityGraph(attributePaths = "studentProfile")
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = "studentProfile")
    List<User> findAllBy();

    long countByRole(UserRole role);
    boolean existsByEmail(String email);
}

package com.skillforge.lms.repository;
import com.skillforge.lms.entity.User;
import com.skillforge.lms.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
public interface UserRepository extends JpaRepository<User, Long> {
    @EntityGraph(attributePaths = "studentProfile")
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = "studentProfile")
    List<User> findAllBy();

    long countByRole(UserRole role);

    /** Поиск студентов по email, имени или фамилии (без учёта регистра). */
    @Query("SELECT u FROM User u WHERE u.role = :role AND (LOWER(u.email) LIKE LOWER(CONCAT('%', :q, '%')) "
            + "OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :q, '%')) "
            + "OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :q, '%'))) ORDER BY u.lastName, u.firstName")
    List<User> searchByRole(@Param("role") UserRole role, @Param("q") String q, Pageable pageable);
    boolean existsByEmail(String email);
}

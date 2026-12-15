package com.skillforge.lms.repository;

import com.skillforge.lms.entity.RefreshToken;
import com.skillforge.lms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByJti(String jti);

    List<RefreshToken> findByUserAndRevokedFalse(User user);

    @Modifying
    @Transactional
    @Query(value = "UPDATE refresh_tokens SET revoked = true, revoked_at = CURRENT_TIMESTAMP WHERE jti = :jti", nativeQuery = true)
    int revokeByJti(String jti);

    @Modifying
    @Transactional
    @Query(value = "UPDATE refresh_tokens SET revoked = true, revoked_at = CURRENT_TIMESTAMP WHERE user_id = :userId", nativeQuery = true)
    int revokeAllByUser(Long userId);
}
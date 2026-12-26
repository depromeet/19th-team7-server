package com.depromeet.scoop.auth.repository;

import com.depromeet.scoop.auth.entity.RefreshToken;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // 같은 토큰으로 재발급을 동시에 요청하면 하나만 1을 받도록, 기존 해시가 그대로일 때만 교체한다.
    @Transactional
    @Modifying
    @Query(
            """
            UPDATE RefreshToken r
            SET r.tokenHash = :newHash, r.expiresAt = :expiresAt
            WHERE r.id = :id AND r.tokenHash = :oldHash
            """)
    int rotate(Long id, String oldHash, String newHash, LocalDateTime expiresAt);

    @Transactional
    @Modifying
    @Query("DELETE FROM RefreshToken r WHERE r.memberId = :memberId")
    void deleteAllByMemberId(Long memberId);

    // 조회 후 삭제하면 동시에 로그아웃할 때 이미 지워진 행 때문에 실패할 수 있어, 한 번의 쿼리로 삭제한다.
    @Transactional
    @Modifying
    @Query("DELETE FROM RefreshToken r WHERE r.tokenHash = :tokenHash")
    void deleteByTokenHash(String tokenHash);
}

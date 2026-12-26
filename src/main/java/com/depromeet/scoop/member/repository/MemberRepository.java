package com.depromeet.scoop.member.repository;

import com.depromeet.scoop.member.entity.Member;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByKakaoId(Long kakaoId);

    // 첫 로그인 요청이 동시에 들어와도 한 명만 등록되게 한다.
    @Transactional
    @Modifying
    @Query(
            value =
                    "INSERT INTO member (kakao_id) VALUES (:kakaoId) ON DUPLICATE KEY UPDATE kakao_id = kakao_id",
            nativeQuery = true)
    void insertIfAbsent(Long kakaoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Member> findWithLockById(Long id);

    // 탈퇴를 동시에 요청해 이미 삭제된 회원이어도 실패하지 않도록, 조회 없이 삭제한다.
    @Transactional
    @Modifying
    @Query("DELETE FROM Member m WHERE m.id = :memberId")
    void deleteByMemberId(Long memberId);
}

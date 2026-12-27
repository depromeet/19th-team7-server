package com.depromeet.scoop.member.service;

import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.member.entity.Member;
import com.depromeet.scoop.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;

    // 한 트랜잭션으로 묶으면 REPEATABLE READ 때문에 동시에 등록된 회원이 재조회에서 보이지 않을 수 있어 묶지 않는다.
    public Long getOrRegisterByKakaoId(Long kakaoId) {
        return memberRepository
                .findByKakaoId(kakaoId)
                .map(Member::getId)
                .orElseGet(() -> register(kakaoId));
    }

    /** 이미 탈퇴한 회원의 토큰으로 요청했는지 확인한다. */
    public void validateMemberExists(Long memberId) {
        if (!memberRepository.existsById(memberId)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
    }

    /** 호출한 쪽의 트랜잭션이 끝날 때까지 회원을 잠근다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockMember(Long memberId) {
        memberRepository
                .findWithLockById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
    }

    private Long register(Long kakaoId) {
        memberRepository.insertIfAbsent(kakaoId);
        return memberRepository.findByKakaoId(kakaoId).orElseThrow().getId();
    }
}

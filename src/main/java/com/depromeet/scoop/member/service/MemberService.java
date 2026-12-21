package com.depromeet.scoop.member.service;

import com.depromeet.scoop.member.entity.Member;
import com.depromeet.scoop.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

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

    private Long register(Long kakaoId) {
        memberRepository.insertIfAbsent(kakaoId);
        return memberRepository.findByKakaoId(kakaoId).orElseThrow().getId();
    }
}

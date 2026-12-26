package com.depromeet.scoop.member.service;

import com.depromeet.scoop.auth.service.AuthService;
import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.infra.kakao.KakaoClient;
import com.depromeet.scoop.inventory.service.InventoryService;
import com.depromeet.scoop.member.entity.Member;
import com.depromeet.scoop.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// AuthService가 MemberService를 사용하므로, 순환 참조가 생기지 않도록 탈퇴를 별도 서비스로 둔다.
@Service
@RequiredArgsConstructor
public class MemberWithdrawalService {

    private final KakaoClient kakaoClient;
    private final AuthService authService;
    private final InventoryService inventoryService;
    private final MemberRepository memberRepository;
    private final TransactionTemplate transactionTemplate;

    // 카카오 응답을 기다리는 동안 DB 커넥션을 잡지 않도록 삭제만 트랜잭션으로 묶는다.
    public void withdraw(Long memberId) {
        Member member =
                memberRepository
                        .findById(memberId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        kakaoClient.unlink(member.getKakaoId());
        transactionTemplate.executeWithoutResult(status -> deleteMemberData(memberId));
    }

    private void deleteMemberData(Long memberId) {
        // 삭제 중에 같은 회원이 로그인해 리프레시 토큰 등이 추가되면 외래 키 때문에 실패하므로 회원을 먼저 잠근다.
        memberRepository.findWithLockById(memberId);
        authService.deleteRefreshTokens(memberId);
        inventoryService.deleteByMemberId(memberId);
        memberRepository.deleteByMemberId(memberId);
    }
}

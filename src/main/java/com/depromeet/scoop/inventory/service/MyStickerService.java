package com.depromeet.scoop.inventory.service;

import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.infra.s3.S3Service;
import com.depromeet.scoop.inventory.dto.UploadUrlResponse;
import com.depromeet.scoop.member.service.MemberService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

@Slf4j
@Service
@RequiredArgsConstructor
public class MyStickerService {

    private static final Set<String> ALLOWED_IMAGE_TYPES =
            Set.of("image/png", "image/jpeg", "image/webp");
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024; // 5MB
    private static final String STICKER_KEY_PREFIX = "mystickers/";
    private static final String UUID_PATTERN = "[0-9a-f-]{36}";

    private final S3Service s3Service;
    private final MemberService memberService;
    private final InventoryStickerService inventoryStickerService;

    public UploadUrlResponse createUploadUrl(
            Long memberId, String contentType, long contentLength) {
        memberService.validateMemberExists(memberId);
        validateImage(contentType, contentLength);

        String imageKey = temporaryKeyPrefix(memberId) + UUID.randomUUID();
        String uploadUrl = s3Service.createUploadUrl(imageKey, contentType, contentLength);
        return new UploadUrlResponse(uploadUrl, imageKey);
    }

    public StickerResponse saveMySticker(Long memberId, String name, String imageKey) {
        memberService.validateMemberExists(memberId);
        validateUploadedImage(imageKey);

        String stickerKey = STICKER_KEY_PREFIX + UUID.randomUUID();
        s3Service.move(imageKey, stickerKey);
        try {
            return inventoryStickerService.saveMemberSticker(
                    memberId, name, s3Service.getUrl(stickerKey));
        } catch (RuntimeException exception) {
            s3Service.delete(stickerKey);
            throw new BusinessException(ErrorCode.MY_STICKER_SAVE_FAILED);
        }
    }

    public void deleteMyStickers(Long memberId, List<Long> stickerIds) {
        memberService.validateMemberExists(memberId);
        if (stickerIds.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        inventoryStickerService.deleteMemberStickers(memberId, stickerIds);
    }

    private void validateUploadedImage(String imageKey) {
        s3Service.findMetadata(imageKey)
                .orElseThrow(() -> new BusinessException(ErrorCode.IMAGE_NOT_FOUND));
    }

    private void validateImage(String contentType, long contentLength) {
        if (!ALLOWED_IMAGE_TYPES.contains(contentType)) {
            throw new BusinessException(ErrorCode.INVALID_IMAGE_TYPE);
        }
        if (contentLength <= 0 || contentLength > MAX_IMAGE_SIZE) {
            throw new BusinessException(ErrorCode.INVALID_IMAGE_SIZE);
        }
    }

    // 등록하지 않은 이미지를 S3가 자동으로 지우고, 등록할 때 본인이 올린 이미지인지 확인할 수 있게 한다.
    private String temporaryKeyPrefix(Long memberId) {
        return "temp/" + memberId + "/";
    }
}

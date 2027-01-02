package com.depromeet.scoop.infra.s3;

import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Service
@RequiredArgsConstructor
public class S3Service {

    private static final Duration UPLOAD_URL_VALIDITY = Duration.ofMinutes(5);

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final S3Properties properties;

    // 이미지 정보를 함께 주고, presignedUrl을 발급 받음
    public String createUploadUrl(String key, String contentType, long contentLength) {
        return s3Presigner
                .presignPutObject(
                        presign ->
                                presign.signatureDuration(UPLOAD_URL_VALIDITY)
                                        .putObjectRequest(
                                                put ->
                                                        put.bucket(properties.bucket())
                                                                .key(key)
                                                                .contentType(contentType)
                                                                .contentLength(contentLength)))
                .url()
                .toString();
    }

    // 서버에서 DB에 이미지 정보를 저장하기 전에 파일의 형식과 크기 등을 조회함
    public Optional<HeadObjectResponse> findMetadata(String key) {
        try {
            return Optional.of(
                    s3Client.headObject(head -> head.bucket(properties.bucket()).key(key)));
        } catch (NoSuchKeyException exception) {
            return Optional.empty();
        }
    }

    // S3에 저장된 이미지의 주소를 만듦. 공개된 경로의 이미지만 이 주소로 볼 수 있음
    public String getUrl(String key) {
        return s3Client
                .utilities()
                .getUrl(url -> url.bucket(properties.bucket()).key(key))
                .toExternalForm();
    }

    // 서버에서 이미지 정보가 확인되면 임시 폴더에서 실제 폴더로 이동한다
    public void move(String sourceKey, String destinationKey) {
        s3Client.copyObject(
                copy ->
                        copy.sourceBucket(properties.bucket())
                                .sourceKey(sourceKey)
                                .destinationBucket(properties.bucket())
                                .destinationKey(destinationKey));
        delete(sourceKey);
    }

    // S3에서 이미지를 삭제함
    public void delete(String key) {
        s3Client.deleteObject(delete -> delete.bucket(properties.bucket()).key(key));
    }
}

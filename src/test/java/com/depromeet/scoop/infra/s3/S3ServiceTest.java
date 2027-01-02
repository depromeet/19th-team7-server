package com.depromeet.scoop.infra.s3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

class S3ServiceTest {

    @Test
    @DisplayName("업로드 URL은 5분 동안 유효하고, 요청한 형식과 크기를 서명에 포함한다")
    void createsUploadUrl() {
        try (S3Presigner presigner =
                S3Presigner.builder()
                        .region(Region.AP_NORTHEAST_2)
                        .credentialsProvider(
                                StaticCredentialsProvider.create(
                                        AwsBasicCredentials.create("test", "test")))
                        .build()) {
            S3Service s3Service =
                    new S3Service(
                            mock(S3Client.class),
                            presigner,
                            new S3Properties("ap-northeast-2", "test-bucket"));

            String uploadUrl = s3Service.createUploadUrl("temp/1/image", "image/png", 1024);

            assertThat(uploadUrl)
                    .contains("test-bucket", "/temp/1/image?", "X-Amz-Expires=300")
                    .contains("X-Amz-SignedHeaders=content-length%3Bcontent-type%3Bhost");
        }
    }

    @Test
    @DisplayName("저장된 이미지의 주소를 만든다")
    void getsUrl() {
        try (S3Client s3Client = S3Client.builder().region(Region.AP_NORTHEAST_2).build()) {
            S3Service s3Service =
                    new S3Service(
                            s3Client,
                            mock(S3Presigner.class),
                            new S3Properties("ap-northeast-2", "test-bucket"));

            assertThat(s3Service.getUrl("mystickers/image"))
                    .isEqualTo(
                            "https://test-bucket.s3.ap-northeast-2.amazonaws.com/mystickers/image");
        }
    }
}

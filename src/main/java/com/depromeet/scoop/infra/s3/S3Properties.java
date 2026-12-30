package com.depromeet.scoop.infra.s3;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("aws.s3")
public record S3Properties(String region, String bucket) {
}

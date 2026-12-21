package com.depromeet.scoop.infra.kakao;

import com.fasterxml.jackson.annotation.JsonProperty;

public record KakaoTokenInfo(Long id, @JsonProperty("app_id") Long appId) {}


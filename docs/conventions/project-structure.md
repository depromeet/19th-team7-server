# 프로젝트 구조

## 패키지 구조 (도메인 기반)
```
src/main/java/com/depromeet/scoop/
├── ScoopApplication.java   # 메인 클래스
├── [도메인명]/                   # 도메인별 패키지 (예: home)
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/
├── global/                       # 공통 설정
│   ├── config/                   # 설정 클래스
│   ├── exception/                # 예외 처리
│   └── common/                   # 공통 응답, 유틸
└── infra/                        # 외부 연동
```
- 도메인 패키지는 루트(`com.depromeet.scoop`) 바로 아래에 둔다
- `global`, `infra`는 도메인 이름으로 쓰지 않는다

## 설정 파일
- `application.properties`: 기본 설정

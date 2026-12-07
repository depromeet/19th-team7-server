package com.depromeet.scoop;

import org.springframework.boot.SpringApplication;

/**
 * 로컬 실행용 진입점. {@code ./gradlew bootTestRun}으로 실행하면 MySQL 컨테이너와 함께 애플리케이션이 뜬다.
 */
public class TestScoopApplication {

	public static void main(String[] args) {
		SpringApplication.from(ScoopApplication::main)
				.with(TestcontainersConfiguration.class)
				.run(args);
	}

}

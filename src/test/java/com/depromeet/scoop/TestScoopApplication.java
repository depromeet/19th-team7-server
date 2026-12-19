package com.depromeet.scoop;

import org.springframework.boot.SpringApplication;

/**
 * 로컬 실행용 진입점. {@code ./gradlew bootTestRun}으로 실행하면 MySQL 컨테이너와 함께 애플리케이션이 뜬다.
 */
public class TestScoopApplication {

	private static final String LOCAL_MYSQL_PORT = "13306";

	public static void main(String[] args) {
		// DB 클라이언트(IntelliJ 등)의 접속 주소가 실행할 때마다 바뀌지 않도록 고정한다.
		System.setProperty(TestcontainersConfiguration.FIXED_PORT_PROPERTY, LOCAL_MYSQL_PORT);
		SpringApplication.from(ScoopApplication::main)
				.with(TestcontainersConfiguration.class)
				.run(args);
	}

}

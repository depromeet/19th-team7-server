package com.depromeet.scoop;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * 테스트와 로컬 실행(bootTestRun)이 함께 쓰는 MySQL 컨테이너 설정.
 * {@code @ServiceConnection}이 컨테이너 접속 정보를 DataSource에 자동으로 연결한다.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	static final String FIXED_PORT_PROPERTY = "scoop.testcontainers.mysql-port";

	@Bean
	@ServiceConnection
	MySQLContainer mysqlContainer(@Value("${" + FIXED_PORT_PROPERTY + ":0}") int fixedPort) {
		MySQLContainer container = new MySQLContainer(DockerImageName.parse("mysql:8.4"));
		// 테스트는 컨테이너가 동시에 여러 개 뜰 수 있어, 포트를 지정한 로컬 실행에서만 고정한다.
		if (fixedPort > 0) {
			container.setPortBindings(List.of(fixedPort + ":" + MySQLContainer.MYSQL_PORT));
		}
		return container;
	}

}

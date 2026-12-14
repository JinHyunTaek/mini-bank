package com.ht.mini_bank;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.oracle.OracleContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	/**
	 * @ServiceConnection은 OracleContainer(TestContainer) 객체의 주소, 계정, 비밀번호 값을 꺼내서
	 * OracleContainer의 스프링의 DB 연결 설정(spring.datasource.url 등) 자리에 대신 넣어줌
	 * getUsername(), getPassword(): Testcontainers Oracle 모듈의 기본값인 test / test로 고정
	 */
	@Bean
	@ServiceConnection
	OracleContainer oracleFreeContainer() {
		return new OracleContainer(DockerImageName.parse("gvenzl/oracle-free:23-slim-faststart"));
	}

}

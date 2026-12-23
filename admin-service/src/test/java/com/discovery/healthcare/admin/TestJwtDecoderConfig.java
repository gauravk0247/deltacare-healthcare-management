package com.discovery.healthcare.admin;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/**
 * Provides a lightweight test {@link JwtDecoder} so Spring Security initializes cleanly
 * without attempting network JWK fetches or Mockito dynamic self-attachment on JDK 25.
 */
@TestConfiguration
public class TestJwtDecoderConfig {

	@Bean
	@Primary
	public JwtDecoder testJwtDecoder() {
		return token -> Jwt.withTokenValue(token)
			.header("alg", "none")
			.claim("sub", "test-user")
			.build();
	}
}

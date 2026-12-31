package com.discovery.healthcare.auth.config;

import com.discovery.healthcare.auth.security.KeycloakRoleConverter;
import com.discovery.healthcare.auth.security.RestAccessDeniedHandler;
import com.discovery.healthcare.auth.security.RestAuthenticationEntryPoint;
import com.discovery.healthcare.auth.tenant.TenantResolutionFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Stateless OAuth2 Resource Server security configuration backed by Keycloak JWTs
 * and multi-tenant request context resolution.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties({KeycloakProperties.class, ServiceClientProperties.class, MailProperties.class})
@RequiredArgsConstructor
public class SecurityConfig {

	private final RestAuthenticationEntryPoint authenticationEntryPoint;
	private final RestAccessDeniedHandler accessDeniedHandler;
	private final TenantResolutionFilter tenantResolutionFilter;

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
			.csrf(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.exceptionHandling(exceptions -> exceptions
				.authenticationEntryPoint(authenticationEntryPoint)
				.accessDeniedHandler(accessDeniedHandler)
			)
			.authorizeHttpRequests(auth -> auth
				.requestMatchers(
					HttpMethod.POST,
					"/api/v1/auth/login",
					"/api/v1/auth/register/patient",
					"/api/v1/auth/refresh",
					"/api/v1/auth/logout",
					"/api/v1/auth/forgot-password",
					"/api/v1/auth/set-password",
					"/api/v1/auth/reset-password"
				).permitAll()
				.requestMatchers(HttpMethod.GET, "/api/v1/auth/password-token/validate").permitAll()
				.requestMatchers("/actuator/health", "/actuator/info").permitAll()
				.requestMatchers("/api/v1/company/**").hasRole("SUPER_ADMIN")
				.requestMatchers("/api/v1/admin/**").hasAnyRole("SUPER_ADMIN", "ADMIN")
				.requestMatchers("/api/v1/users/patients/**").hasAnyRole("SUPER_ADMIN", "ADMIN", "PROVIDER", "STAFF", "RECEPTIONIST")
				.anyRequest().authenticated()
			)
			.oauth2ResourceServer(oauth2 -> oauth2
				.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
			)
			.addFilterAfter(tenantResolutionFilter, BearerTokenAuthenticationFilter.class)
			.build();
	}

	@Bean
	public JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
		converter.setPrincipalClaimName("preferred_username");
		return converter;
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}

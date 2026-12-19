package com.discovery.healthcare.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for connecting to Keycloak OIDC and Admin REST APIs.
 */
@ConfigurationProperties(prefix = "app.keycloak")
public record KeycloakProperties(
	boolean enabled,
	String serverUrl,
	String realm,
	String clientId,
	String clientSecret,
	String adminRealm,
	String adminClientId,
	String adminUsername,
	String adminPassword
) {
}

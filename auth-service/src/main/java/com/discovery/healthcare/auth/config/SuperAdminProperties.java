package com.discovery.healthcare.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Seed configuration for the single platform SUPER_ADMIN account.
 */
@ConfigurationProperties(prefix = "app.super-admin")
public record SuperAdminProperties(
	String username,
	String email,
	String password,
	String fullName
) {
}

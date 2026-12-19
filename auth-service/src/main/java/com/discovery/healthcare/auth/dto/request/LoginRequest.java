package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Credentials payload for authenticating an existing user in a tenant (or PLATFORM for SUPER_ADMIN).
 */
public record LoginRequest(
	@NotBlank(message = "Username or email is required")
	String usernameOrEmail,

	@NotBlank(message = "Password is required")
	String password,

	String tenantId
) {
	public LoginRequest(String usernameOrEmail, String password) {
		this(usernameOrEmail, password, null);
	}
}

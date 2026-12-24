package com.discovery.healthcare.auth.dto.request;

import com.discovery.healthcare.auth.entity.PortalType;
import jakarta.validation.constraints.NotBlank;

/**
 * Credentials payload for authenticating an existing user in a tenant (or PLATFORM for SUPER_ADMIN).
 * Optional {@code domain} and {@code portalType} allow white-label Admin, Provider, and Patient UIs
 * to resolve the tenant by custom domain and enforce role-to-portal isolation.
 */
public record LoginRequest(
	@NotBlank(message = "Username or email is required")
	String usernameOrEmail,

	@NotBlank(message = "Password is required")
	String password,

	String tenantId,

	String domain,

	PortalType portalType
) {
	public LoginRequest(String usernameOrEmail, String password) {
		this(usernameOrEmail, password, null, null, null);
	}

	public LoginRequest(String usernameOrEmail, String password, String tenantId) {
		this(usernameOrEmail, password, tenantId, null, null);
	}
}

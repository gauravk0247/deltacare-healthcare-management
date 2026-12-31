package com.discovery.healthcare.auth.dto.request;

import com.discovery.healthcare.auth.entity.PortalType;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload to trigger a password reset email for a user in a tenant portal.
 */
public record ForgotPasswordRequest(
	@NotBlank(message = "Username or email is required")
	String usernameOrEmail,

	String tenantId,

	String domain,

	PortalType portalType
) {
}

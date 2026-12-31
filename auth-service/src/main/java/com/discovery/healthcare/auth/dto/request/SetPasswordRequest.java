package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for setting an initial password from an invite link
 * or resetting a forgotten password from a reset link.
 */
public record SetPasswordRequest(
	@NotBlank(message = "Token is required")
	String token,

	@NotBlank(message = "New password is required")
	@Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
	String newPassword,

	String confirmPassword
) {
}

package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for resetting an existing user or admin account password.
 */
public record ResetPasswordRequest(
	@NotBlank(message = "New password is required")
	@Size(min = 8, max = 100, message = "New password must be between 8 and 100 characters")
	String newPassword
) {
}

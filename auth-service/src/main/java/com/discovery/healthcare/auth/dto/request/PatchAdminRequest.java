package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Partial-update (PATCH) request payload for updating an {@code ADMIN} account profile.
 * Null fields are left unchanged.
 */
public record PatchAdminRequest(
	@Email(message = "Email must be valid")
	@Size(max = 150, message = "Email must not exceed 150 characters")
	String email,

	@Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
	String fullName,

	Boolean enabled
) {
}

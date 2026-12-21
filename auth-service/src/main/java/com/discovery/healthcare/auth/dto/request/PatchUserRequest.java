package com.discovery.healthcare.auth.dto.request;

import com.discovery.healthcare.auth.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Partial-update (PATCH) request payload for updating a user account.
 * Null fields are left unchanged.
 */
public record PatchUserRequest(
	@Email(message = "Email must be valid")
	@Size(max = 150, message = "Email must not exceed 150 characters")
	String email,

	@Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
	String fullName,

	Role role,

	Boolean enabled
) {
}

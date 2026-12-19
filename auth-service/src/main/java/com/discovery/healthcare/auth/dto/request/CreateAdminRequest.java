package com.discovery.healthcare.auth.dto.request;

import com.discovery.healthcare.auth.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for provisioning a user account (ADMIN, PROVIDER, PATIENT, STAFF, etc.)
 * within a tenant organization. {@link Role#SUPER_ADMIN} cannot be created via this payload.
 */
public record CreateAdminRequest(
	@NotBlank(message = "Username is required")
	@Size(min = 3, max = 100, message = "Username must be between 3 and 100 characters")
	String username,

	@NotBlank(message = "Email is required")
	@Email(message = "Email must be valid")
	@Size(max = 150, message = "Email must not exceed 150 characters")
	String email,

	@NotBlank(message = "Password is required")
	@Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
	String password,

	@NotBlank(message = "Full name is required")
	@Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
	String fullName,

	Role role,

	String tenantId
) {
	public CreateAdminRequest(String username, String email, String password, String fullName) {
		this(username, email, password, fullName, Role.ADMIN, null);
	}
}

package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Self-registration payload for a patient signing up on a hospital tenant's white-label patient portal.
 */
public record PatientRegistrationRequest(
	String tenantId,

	String domain,

	@NotBlank(message = "Username is required")
	@Pattern(regexp = "^[a-zA-Z0-9._-]{3,100}$", message = "Username must be 3-100 characters using letters, digits, dot, underscore, or hyphen")
	String username,

	@NotBlank(message = "Email is required")
	@Email(message = "Email must be valid")
	String email,

	@NotBlank(message = "Password is required")
	@Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
	String password,

	@NotBlank(message = "Full name is required")
	@Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
	String fullName
) {
}

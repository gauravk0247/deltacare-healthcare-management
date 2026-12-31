package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Scoped payload allowing clinical staff ({@code PROVIDER}, {@code STAFF}, {@code RECEPTIONIST})
 * as well as {@code ADMIN}/{@code SUPER_ADMIN} to provision a {@code PATIENT} login account
 * within their own tenant and optionally send a set-password invite email.
 */
public record CreatePatientAccountRequest(
	@Size(min = 3, max = 100, message = "Username must be between 3 and 100 characters")
	String username,

	@NotBlank(message = "Email is required")
	@Email(message = "Email must be valid")
	@Size(max = 150, message = "Email must not exceed 150 characters")
	String email,

	@Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
	String password,

	@NotBlank(message = "Full name is required")
	@Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
	String fullName,

	String tenantId,

	Boolean sendInviteEmail
) {
}

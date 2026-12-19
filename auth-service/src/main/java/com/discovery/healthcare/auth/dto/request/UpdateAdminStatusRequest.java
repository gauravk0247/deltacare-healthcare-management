package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.NotNull;

/**
 * Request payload to enable or disable an ADMIN account.
 */
public record UpdateAdminStatusRequest(
	@NotNull(message = "Enabled status is required")
	Boolean enabled
) {
}

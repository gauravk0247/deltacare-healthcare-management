package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.NotNull;

/**
 * Request payload to activate or deactivate a healthcare provider tenant.
 */
public record UpdateTenantStatusRequest(
	@NotNull(message = "Enabled status is required")
	Boolean enabled
) {
}

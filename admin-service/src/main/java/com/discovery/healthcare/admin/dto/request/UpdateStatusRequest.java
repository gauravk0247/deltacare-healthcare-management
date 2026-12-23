package com.discovery.healthcare.admin.dto.request;

import jakarta.validation.constraints.NotNull;

/**
 * Toggle request payload for enabling/disabling a portal, branding profile, or facility.
 */
public record UpdateStatusRequest(
	@NotNull(message = "Enabled status is required")
	Boolean enabled
) {
}

package com.discovery.healthcare.provider.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
	@NotNull(message = "enabled flag is required")
	Boolean enabled
) {
}

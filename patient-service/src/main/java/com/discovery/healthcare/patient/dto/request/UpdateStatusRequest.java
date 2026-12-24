package com.discovery.healthcare.patient.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
	@NotNull(message = "enabled flag is required")
	Boolean enabled
) {
}

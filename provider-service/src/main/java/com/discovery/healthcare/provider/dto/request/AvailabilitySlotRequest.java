package com.discovery.healthcare.provider.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.DayOfWeek;

public record AvailabilitySlotRequest(
	@NotNull(message = "dayOfWeek is required")
	DayOfWeek dayOfWeek,

	@NotBlank(message = "startTime is required")
	@Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "startTime must use HH:mm format")
	String startTime,

	@NotBlank(message = "endTime is required")
	@Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "endTime must use HH:mm format")
	String endTime,

	@Min(value = 5, message = "slotDurationMinutes must be at least 5")
	@Max(value = 240, message = "slotDurationMinutes must be at most 240")
	Integer slotDurationMinutes,

	Boolean telehealthAllowed,

	Boolean active
) {
}

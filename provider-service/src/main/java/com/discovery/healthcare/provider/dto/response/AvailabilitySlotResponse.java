package com.discovery.healthcare.provider.dto.response;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.UUID;

public record AvailabilitySlotResponse(
	UUID id,
	String tenantId,
	UUID providerId,
	DayOfWeek dayOfWeek,
	String startTime,
	String endTime,
	int slotDurationMinutes,
	boolean telehealthAllowed,
	boolean active,
	Instant createdAt,
	Instant updatedAt
) {
}

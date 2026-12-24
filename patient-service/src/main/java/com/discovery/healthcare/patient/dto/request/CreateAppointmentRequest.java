package com.discovery.healthcare.patient.dto.request;

import com.discovery.healthcare.patient.entity.AppointmentType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record CreateAppointmentRequest(
	@NotNull(message = "providerId is required")
	UUID providerId,

	@Size(max = 200)
	String providerName,

	UUID facilityId,

	@NotNull(message = "appointmentType is required")
	AppointmentType appointmentType,

	@NotNull(message = "scheduledStart is required")
	Instant scheduledStart,

	@NotNull(message = "scheduledEnd is required")
	Instant scheduledEnd,

	@Size(max = 500)
	String reasonForVisit,

	@Size(max = 1000)
	String clinicalNotes
) {
}

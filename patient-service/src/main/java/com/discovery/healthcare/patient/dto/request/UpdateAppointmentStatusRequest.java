package com.discovery.healthcare.patient.dto.request;

import com.discovery.healthcare.patient.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateAppointmentStatusRequest(
	@NotNull(message = "status is required")
	AppointmentStatus status,

	@Size(max = 500)
	String cancellationReason,

	@Size(max = 1000)
	String clinicalNotes
) {
}

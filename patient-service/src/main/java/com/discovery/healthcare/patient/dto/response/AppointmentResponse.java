package com.discovery.healthcare.patient.dto.response;

import com.discovery.healthcare.patient.entity.AppointmentStatus;
import com.discovery.healthcare.patient.entity.AppointmentType;

import java.time.Instant;
import java.util.UUID;

public record AppointmentResponse(
	UUID id,
	String tenantId,
	UUID patientId,
	UUID providerId,
	String providerName,
	UUID facilityId,
	AppointmentType appointmentType,
	AppointmentStatus status,
	Instant scheduledStart,
	Instant scheduledEnd,
	String reasonForVisit,
	String clinicalNotes,
	String cancellationReason,
	Instant createdAt,
	Instant updatedAt
) {
}

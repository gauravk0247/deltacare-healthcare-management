package com.discovery.healthcare.patient.dto.response;

public record PatientPortalContextResponse(
	String tenantId,
	String username,
	PortalBrandingInfo branding,
	PatientResponse profile,
	long upcomingAppointmentCount
) {
}

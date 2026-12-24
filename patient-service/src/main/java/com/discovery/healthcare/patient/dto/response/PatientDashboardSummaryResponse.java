package com.discovery.healthcare.patient.dto.response;

public record PatientDashboardSummaryResponse(
	String tenantId,
	long totalPatients,
	long activePatients,
	long upcomingAppointments,
	long completedAppointments,
	long cancelledAppointments
) {
}

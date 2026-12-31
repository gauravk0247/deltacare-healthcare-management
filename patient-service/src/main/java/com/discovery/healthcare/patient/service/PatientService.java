package com.discovery.healthcare.patient.service;

import com.discovery.healthcare.patient.dto.request.CreateAppointmentRequest;
import com.discovery.healthcare.patient.dto.request.CreatePatientRequest;
import com.discovery.healthcare.patient.dto.request.UpdateAppointmentStatusRequest;
import com.discovery.healthcare.patient.dto.request.UpdatePatientRequest;
import com.discovery.healthcare.patient.dto.response.AppointmentResponse;
import com.discovery.healthcare.patient.dto.response.InviteActionResponse;
import com.discovery.healthcare.patient.dto.response.PageResponse;
import com.discovery.healthcare.patient.dto.response.PatientDashboardSummaryResponse;
import com.discovery.healthcare.patient.dto.response.PatientPortalContextResponse;
import com.discovery.healthcare.patient.dto.response.PatientResponse;
import com.discovery.healthcare.patient.entity.AppointmentStatus;
import com.discovery.healthcare.patient.entity.Gender;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.UUID;

public interface PatientService {

	PatientResponse createPatient(CreatePatientRequest request, Authentication authentication);

	PageResponse<PatientResponse> listPatients(
		String tenantId,
		Boolean active,
		Gender gender,
		UUID primaryProviderId,
		String search,
		boolean includeDeleted,
		int page,
		int size,
		String sortBy,
		String sortDir,
		Authentication authentication
	);

	PatientResponse getPatientById(UUID id, String tenantId, Authentication authentication);

	PatientResponse getMyProfile(Authentication authentication);

	PatientResponse updateMyProfile(UpdatePatientRequest request, Authentication authentication);

	PatientResponse updatePatient(UUID id, UpdatePatientRequest request, String tenantId, Authentication authentication);

	PatientResponse updateStatus(UUID id, boolean enabled, String tenantId, Authentication authentication);

	InviteActionResponse resendPatientInvite(UUID id, String tenantId, Authentication authentication);

	void deletePatient(UUID id, String tenantId, Authentication authentication);

	AppointmentResponse createAppointment(
		UUID patientId,
		CreateAppointmentRequest request,
		String tenantId,
		Authentication authentication
	);

	AppointmentResponse createMyAppointment(CreateAppointmentRequest request, Authentication authentication);

	PageResponse<AppointmentResponse> listPatientAppointments(
		UUID patientId,
		AppointmentStatus status,
		Instant from,
		Instant to,
		String tenantId,
		int page,
		int size,
		Authentication authentication
	);

	PageResponse<AppointmentResponse> listMyAppointments(
		AppointmentStatus status,
		Instant from,
		Instant to,
		int page,
		int size,
		Authentication authentication
	);

	PageResponse<AppointmentResponse> listAppointments(
		UUID providerId,
		AppointmentStatus status,
		Instant from,
		Instant to,
		String tenantId,
		int page,
		int size,
		Authentication authentication
	);

	AppointmentResponse updateAppointmentStatus(
		UUID appointmentId,
		UpdateAppointmentStatusRequest request,
		String tenantId,
		Authentication authentication
	);

	PatientDashboardSummaryResponse getDashboardSummary(String tenantId, Authentication authentication);

	PatientPortalContextResponse getPortalContext(String tenantId, Authentication authentication);
}

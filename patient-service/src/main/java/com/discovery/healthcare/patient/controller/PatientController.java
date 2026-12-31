package com.discovery.healthcare.patient.controller;

import com.discovery.healthcare.patient.dto.request.CreateAppointmentRequest;
import com.discovery.healthcare.patient.dto.request.CreatePatientRequest;
import com.discovery.healthcare.patient.dto.request.UpdateAppointmentStatusRequest;
import com.discovery.healthcare.patient.dto.request.UpdatePatientRequest;
import com.discovery.healthcare.patient.dto.request.UpdateStatusRequest;
import com.discovery.healthcare.patient.dto.response.ApiResponse;
import com.discovery.healthcare.patient.dto.response.AppointmentResponse;
import com.discovery.healthcare.patient.dto.response.InviteActionResponse;
import com.discovery.healthcare.patient.dto.response.PageResponse;
import com.discovery.healthcare.patient.dto.response.PatientDashboardSummaryResponse;
import com.discovery.healthcare.patient.dto.response.PatientPortalContextResponse;
import com.discovery.healthcare.patient.dto.response.PatientResponse;
import com.discovery.healthcare.patient.entity.AppointmentStatus;
import com.discovery.healthcare.patient.entity.Gender;
import com.discovery.healthcare.patient.service.PatientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

/**
 * Multi-tenant, white-label REST APIs for the Patient Portal, Patient Management, and Appointments.
 */
@RestController
@RequestMapping("/api/v1/patients")
@RequiredArgsConstructor
public class PatientController {

	private final PatientService patientService;

	@GetMapping("/portal-context")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PATIENT', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST')")
	public ResponseEntity<ApiResponse<PatientPortalContextResponse>> getPortalContext(
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		PatientPortalContextResponse context = patientService.getPortalContext(tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Patient portal context fetched", context));
	}

	@GetMapping("/dashboard/summary")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST')")
	public ResponseEntity<ApiResponse<PatientDashboardSummaryResponse>> getDashboardSummary(
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		PatientDashboardSummaryResponse summary = patientService.getDashboardSummary(tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Patient dashboard summary fetched", summary));
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'STAFF', 'RECEPTIONIST')")
	public ResponseEntity<ApiResponse<PatientResponse>> createPatient(
		@Valid @RequestBody CreatePatientRequest request,
		Authentication authentication
	) {
		PatientResponse created = patientService.createPatient(request, authentication);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
			.path("/{id}")
			.buildAndExpand(created.id())
			.toUri();
		return ResponseEntity.created(location)
			.body(ApiResponse.ok("Patient created successfully", created));
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST')")
	public ResponseEntity<ApiResponse<PageResponse<PatientResponse>>> listPatients(
		@RequestParam(required = false) String tenantId,
		@RequestParam(required = false) Boolean active,
		@RequestParam(required = false) Gender gender,
		@RequestParam(required = false) UUID primaryProviderId,
		@RequestParam(required = false) String search,
		@RequestParam(defaultValue = "false") boolean includeDeleted,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size,
		@RequestParam(defaultValue = "createdAt") String sortBy,
		@RequestParam(defaultValue = "desc") String sortDir,
		Authentication authentication
	) {
		PageResponse<PatientResponse> result = patientService.listPatients(
			tenantId, active, gender, primaryProviderId, search, includeDeleted,
			page, size, sortBy, sortDir, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Patients fetched", result));
	}

	@GetMapping("/me")
	@PreAuthorize("hasRole('PATIENT')")
	public ResponseEntity<ApiResponse<PatientResponse>> getMyProfile(Authentication authentication) {
		PatientResponse profile = patientService.getMyProfile(authentication);
		return ResponseEntity.ok(ApiResponse.ok("Patient profile fetched", profile));
	}

	@PutMapping("/me")
	@PreAuthorize("hasRole('PATIENT')")
	public ResponseEntity<ApiResponse<PatientResponse>> updateMyProfile(
		@Valid @RequestBody UpdatePatientRequest request,
		Authentication authentication
	) {
		PatientResponse updated = patientService.updateMyProfile(request, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Patient profile updated", updated));
	}

	@PatchMapping("/me")
	@PreAuthorize("hasRole('PATIENT')")
	public ResponseEntity<ApiResponse<PatientResponse>> patchMyProfile(
		@Valid @RequestBody UpdatePatientRequest request,
		Authentication authentication
	) {
		PatientResponse updated = patientService.updateMyProfile(request, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Patient profile updated", updated));
	}

	@GetMapping("/me/appointments")
	@PreAuthorize("hasRole('PATIENT')")
	public ResponseEntity<ApiResponse<PageResponse<AppointmentResponse>>> listMyAppointments(
		@RequestParam(required = false) AppointmentStatus status,
		@RequestParam(required = false) Instant from,
		@RequestParam(required = false) Instant to,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size,
		Authentication authentication
	) {
		PageResponse<AppointmentResponse> result = patientService.listMyAppointments(
			status, from, to, page, size, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Appointments fetched", result));
	}

	@PostMapping("/me/appointments")
	@PreAuthorize("hasRole('PATIENT')")
	public ResponseEntity<ApiResponse<AppointmentResponse>> createMyAppointment(
		@Valid @RequestBody CreateAppointmentRequest request,
		Authentication authentication
	) {
		AppointmentResponse created = patientService.createMyAppointment(request, authentication);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
			.path("/api/v1/patients/appointments/{id}")
			.buildAndExpand(created.id())
			.toUri();
		return ResponseEntity.created(location)
			.body(ApiResponse.ok("Appointment booked successfully", created));
	}

	@GetMapping("/appointments")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST')")
	public ResponseEntity<ApiResponse<PageResponse<AppointmentResponse>>> listAppointments(
		@RequestParam(required = false) UUID providerId,
		@RequestParam(required = false) AppointmentStatus status,
		@RequestParam(required = false) Instant from,
		@RequestParam(required = false) Instant to,
		@RequestParam(required = false) String tenantId,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size,
		Authentication authentication
	) {
		PageResponse<AppointmentResponse> result = patientService.listAppointments(
			providerId, status, from, to, tenantId, page, size, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Appointments fetched", result));
	}

	@PatchMapping("/appointments/{appointmentId}/status")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST', 'PATIENT')")
	public ResponseEntity<ApiResponse<AppointmentResponse>> updateAppointmentStatus(
		@PathVariable UUID appointmentId,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody UpdateAppointmentStatusRequest request,
		Authentication authentication
	) {
		AppointmentResponse updated = patientService.updateAppointmentStatus(
			appointmentId, request, tenantId, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Appointment status updated", updated));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST', 'PATIENT')")
	public ResponseEntity<ApiResponse<PatientResponse>> getPatientById(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		PatientResponse patient = patientService.getPatientById(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Patient fetched", patient));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'STAFF', 'RECEPTIONIST')")
	public ResponseEntity<ApiResponse<PatientResponse>> updatePatient(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody UpdatePatientRequest request,
		Authentication authentication
	) {
		PatientResponse updated = patientService.updatePatient(id, request, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Patient updated successfully", updated));
	}

	@PatchMapping("/{id}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'STAFF', 'RECEPTIONIST')")
	public ResponseEntity<ApiResponse<PatientResponse>> patchPatient(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody UpdatePatientRequest request,
		Authentication authentication
	) {
		PatientResponse updated = patientService.updatePatient(id, request, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Patient updated successfully", updated));
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
	public ResponseEntity<ApiResponse<PatientResponse>> updateStatus(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody UpdateStatusRequest request,
		Authentication authentication
	) {
		PatientResponse updated = patientService.updateStatus(id, request.enabled(), tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Patient status updated", updated));
	}

	@PostMapping("/{id}/resend-invite")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'STAFF', 'RECEPTIONIST')")
	public ResponseEntity<ApiResponse<InviteActionResponse>> resendPatientInvite(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		InviteActionResponse response = patientService.resendPatientInvite(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok(response.message(), response));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
	public ResponseEntity<ApiResponse<Void>> deletePatient(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		patientService.deletePatient(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Patient deleted", null));
	}

	@PostMapping("/{patientId}/appointments")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'STAFF', 'RECEPTIONIST', 'PATIENT')")
	public ResponseEntity<ApiResponse<AppointmentResponse>> createAppointment(
		@PathVariable UUID patientId,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody CreateAppointmentRequest request,
		Authentication authentication
	) {
		AppointmentResponse created = patientService.createAppointment(patientId, request, tenantId, authentication);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
			.path("/api/v1/patients/appointments/{id}")
			.buildAndExpand(created.id())
			.toUri();
		return ResponseEntity.created(location)
			.body(ApiResponse.ok("Appointment booked successfully", created));
	}

	@GetMapping("/{patientId}/appointments")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST', 'PATIENT')")
	public ResponseEntity<ApiResponse<PageResponse<AppointmentResponse>>> listPatientAppointments(
		@PathVariable UUID patientId,
		@RequestParam(required = false) AppointmentStatus status,
		@RequestParam(required = false) Instant from,
		@RequestParam(required = false) Instant to,
		@RequestParam(required = false) String tenantId,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size,
		Authentication authentication
	) {
		PageResponse<AppointmentResponse> result = patientService.listPatientAppointments(
			patientId, status, from, to, tenantId, page, size, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Patient appointments fetched", result));
	}
}

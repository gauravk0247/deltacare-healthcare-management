package com.discovery.healthcare.patient.client;

import com.discovery.healthcare.patient.dto.response.ApiResponse;
import com.discovery.healthcare.patient.dto.response.InviteActionResponse;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

/**
 * Calls {@code auth-service}'s role-scoped patient provisioning endpoints
 * ({@code /api/v1/users/patients}) so {@code PROVIDER}, {@code STAFF}, and
 * {@code RECEPTIONIST} users can provision and invite {@code PATIENT} accounts
 * within their own tenant without requiring {@code ADMIN} privileges.
 */
@FeignClient(
	name = "auth-service",
	contextId = "patientAuthUserClient",
	url = "${app.services.auth-service-url:}",
	path = "/api/v1/users/patients"
)
public interface AuthUserFeignClient {

	@PostMapping
	ApiResponse<AuthUserSummary> createPatientUser(@RequestBody CreatePatientUserPayload request);

	@PostMapping("/{id}/resend-invite")
	ApiResponse<InviteActionResponse> resendPatientInvite(
		@PathVariable("id") UUID id,
		@RequestParam(value = "tenantId", required = false) String tenantId
	);

	record CreatePatientUserPayload(
		String username,
		String email,
		String password,
		String fullName,
		String tenantId,
		Boolean sendInviteEmail
	) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record AuthUserSummary(
		UUID id,
		String tenantId,
		String username,
		String email,
		String role,
		Boolean passwordSet,
		Boolean emailVerified
	) {
		public AuthUserSummary(UUID id, String tenantId, String username, String email, String role) {
			this(id, tenantId, username, email, role, true, true);
		}
	}
}

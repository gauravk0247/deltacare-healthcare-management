package com.discovery.healthcare.auth.controller;

import com.discovery.healthcare.auth.dto.request.CreatePatientAccountRequest;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.dto.response.InviteActionResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.service.AdminManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Role-scoped endpoints allowing clinical staff ({@code PROVIDER}, {@code STAFF}, {@code RECEPTIONIST})
 * and administrators to provision {@code PATIENT} login accounts and resend set-password invites
 * strictly within their tenant scope.
 */
@RestController
@RequestMapping("/api/v1/users/patients")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'STAFF', 'RECEPTIONIST')")
@RequiredArgsConstructor
public class PatientProvisioningController {

	private final AdminManagementService adminManagementService;

	@PostMapping
	public ResponseEntity<ApiResponse<UserResponse>> provisionPatientAccount(
		@Valid @RequestBody CreatePatientAccountRequest request,
		Authentication authentication
	) {
		UserResponse created = adminManagementService.provisionPatientAccount(request, authentication);
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.ok("Patient login account created successfully", created));
	}

	@PostMapping("/{id}/resend-invite")
	public ResponseEntity<ApiResponse<InviteActionResponse>> resendPatientInvite(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		InviteActionResponse response = adminManagementService.resendPatientInvite(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok(response.message(), response));
	}
}

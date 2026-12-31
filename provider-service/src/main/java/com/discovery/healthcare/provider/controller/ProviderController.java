package com.discovery.healthcare.provider.controller;

import com.discovery.healthcare.provider.dto.request.AvailabilitySlotRequest;
import com.discovery.healthcare.provider.dto.request.CreateProviderRequest;
import com.discovery.healthcare.provider.dto.request.UpdateProviderRequest;
import com.discovery.healthcare.provider.dto.request.UpdateStatusRequest;
import com.discovery.healthcare.provider.dto.response.ApiResponse;
import com.discovery.healthcare.provider.dto.response.AvailabilitySlotResponse;
import com.discovery.healthcare.provider.dto.response.InviteActionResponse;
import com.discovery.healthcare.provider.dto.response.PageResponse;
import com.discovery.healthcare.provider.dto.response.ProviderDashboardSummaryResponse;
import com.discovery.healthcare.provider.dto.response.ProviderPortalContextResponse;
import com.discovery.healthcare.provider.dto.response.ProviderResponse;
import com.discovery.healthcare.provider.service.ProviderService;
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
import java.util.List;
import java.util.UUID;

/**
 * Multi-tenant, white-label REST APIs for the Provider Portal and Admin Provider Management.
 */
@RestController
@RequestMapping("/api/v1/providers")
@RequiredArgsConstructor
public class ProviderController {

	private final ProviderService providerService;

	@GetMapping("/portal-context")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST', 'BILLING_SPECIALIST')")
	public ResponseEntity<ApiResponse<ProviderPortalContextResponse>> getPortalContext(
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		ProviderPortalContextResponse context = providerService.getPortalContext(tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider portal context fetched", context));
	}

	@GetMapping("/dashboard/summary")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST')")
	public ResponseEntity<ApiResponse<ProviderDashboardSummaryResponse>> getDashboardSummary(
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		ProviderDashboardSummaryResponse summary = providerService.getDashboardSummary(tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider dashboard summary fetched", summary));
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
	public ResponseEntity<ApiResponse<ProviderResponse>> createProvider(
		@Valid @RequestBody CreateProviderRequest request,
		Authentication authentication
	) {
		ProviderResponse created = providerService.createProvider(request, authentication);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
			.path("/{id}")
			.buildAndExpand(created.id())
			.toUri();
		return ResponseEntity.created(location)
			.body(ApiResponse.ok("Provider created successfully", created));
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST', 'BILLING_SPECIALIST', 'PATIENT')")
	public ResponseEntity<ApiResponse<PageResponse<ProviderResponse>>> listProviders(
		@RequestParam(required = false) String tenantId,
		@RequestParam(required = false) Boolean active,
		@RequestParam(required = false) Boolean acceptingNewPatients,
		@RequestParam(required = false) UUID facilityId,
		@RequestParam(required = false) String specialty,
		@RequestParam(required = false) String search,
		@RequestParam(defaultValue = "false") boolean includeDeleted,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size,
		@RequestParam(defaultValue = "createdAt") String sortBy,
		@RequestParam(defaultValue = "desc") String sortDir,
		Authentication authentication
	) {
		PageResponse<ProviderResponse> result = providerService.listProviders(
			tenantId, active, acceptingNewPatients, facilityId, specialty, search,
			includeDeleted, page, size, sortBy, sortDir, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Providers fetched", result));
	}

	@GetMapping("/me")
	@PreAuthorize("hasAnyRole('PROVIDER', 'NURSE')")
	public ResponseEntity<ApiResponse<ProviderResponse>> getMyProfile(Authentication authentication) {
		ProviderResponse profile = providerService.getMyProfile(authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider profile fetched", profile));
	}

	@PutMapping("/me")
	@PreAuthorize("hasAnyRole('PROVIDER', 'NURSE')")
	public ResponseEntity<ApiResponse<ProviderResponse>> updateMyProfile(
		@Valid @RequestBody UpdateProviderRequest request,
		Authentication authentication
	) {
		ProviderResponse updated = providerService.updateMyProfile(request, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider profile updated", updated));
	}

	@PatchMapping("/me")
	@PreAuthorize("hasAnyRole('PROVIDER', 'NURSE')")
	public ResponseEntity<ApiResponse<ProviderResponse>> patchMyProfile(
		@Valid @RequestBody UpdateProviderRequest request,
		Authentication authentication
	) {
		ProviderResponse updated = providerService.updateMyProfile(request, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider profile updated", updated));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST', 'BILLING_SPECIALIST', 'PATIENT')")
	public ResponseEntity<ApiResponse<ProviderResponse>> getProviderById(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		ProviderResponse provider = providerService.getProviderById(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider fetched", provider));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
	public ResponseEntity<ApiResponse<ProviderResponse>> updateProvider(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody UpdateProviderRequest request,
		Authentication authentication
	) {
		ProviderResponse updated = providerService.updateProvider(id, request, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider updated successfully", updated));
	}

	@PatchMapping("/{id}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
	public ResponseEntity<ApiResponse<ProviderResponse>> patchProvider(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody UpdateProviderRequest request,
		Authentication authentication
	) {
		ProviderResponse updated = providerService.updateProvider(id, request, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider updated successfully", updated));
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
	public ResponseEntity<ApiResponse<ProviderResponse>> updateStatus(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody UpdateStatusRequest request,
		Authentication authentication
	) {
		ProviderResponse updated = providerService.updateStatus(id, request.enabled(), tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider status updated", updated));
	}

	@PostMapping("/{id}/resend-invite")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
	public ResponseEntity<ApiResponse<InviteActionResponse>> resendProviderInvite(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		InviteActionResponse response = providerService.resendProviderInvite(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok(response.message(), response));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
	public ResponseEntity<ApiResponse<Void>> deleteProvider(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		providerService.deleteProvider(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider deleted", null));
	}

	@GetMapping("/{id}/availability")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER', 'NURSE', 'STAFF', 'RECEPTIONIST', 'PATIENT')")
	public ResponseEntity<ApiResponse<List<AvailabilitySlotResponse>>> getAvailability(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		List<AvailabilitySlotResponse> slots = providerService.getAvailability(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider availability fetched", slots));
	}

	@PutMapping("/{id}/availability")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER')")
	public ResponseEntity<ApiResponse<List<AvailabilitySlotResponse>>> replaceAvailability(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody List<AvailabilitySlotRequest> slots,
		Authentication authentication
	) {
		List<AvailabilitySlotResponse> saved = providerService.replaceAvailability(id, slots, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Provider availability updated", saved));
	}

	@DeleteMapping("/{id}/availability/{slotId}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROVIDER')")
	public ResponseEntity<ApiResponse<Void>> deleteAvailabilitySlot(
		@PathVariable UUID id,
		@PathVariable UUID slotId,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		providerService.deleteAvailabilitySlot(id, slotId, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Availability slot deleted", null));
	}
}

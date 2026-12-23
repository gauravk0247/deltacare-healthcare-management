package com.discovery.healthcare.admin.controller;

import com.discovery.healthcare.admin.dto.request.CreateFacilityRequest;
import com.discovery.healthcare.admin.dto.request.UpdateFacilityRequest;
import com.discovery.healthcare.admin.dto.request.UpdateStatusRequest;
import com.discovery.healthcare.admin.dto.response.ApiResponse;
import com.discovery.healthcare.admin.dto.response.FacilityResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.entity.FacilityType;
import com.discovery.healthcare.admin.service.TenantFacilityService;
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
import java.util.UUID;

/**
 * REST endpoints for managing hospital facilities, clinics, and care locations per tenant.
 */
@RestController
@RequestMapping("/api/v1/admin/tenants/{tenantId}/facilities")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
@RequiredArgsConstructor
public class TenantFacilityController {

	private final TenantFacilityService facilityService;

	@PostMapping
	public ResponseEntity<ApiResponse<FacilityResponse>> createFacility(
		@PathVariable UUID tenantId,
		@Valid @RequestBody CreateFacilityRequest request,
		Authentication authentication
	) {
		FacilityResponse created = facilityService.createFacility(tenantId, request, authentication);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
			.path("/{id}")
			.buildAndExpand(created.id())
			.toUri();
		return ResponseEntity.created(location)
			.body(ApiResponse.ok("Facility created successfully", created));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<FacilityResponse>>> listFacilities(
		@PathVariable UUID tenantId,
		@RequestParam(required = false) Boolean active,
		@RequestParam(required = false) FacilityType facilityType,
		@RequestParam(required = false) String search,
		@RequestParam(defaultValue = "false") boolean includeDeleted,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size,
		@RequestParam(defaultValue = "createdAt") String sortBy,
		@RequestParam(defaultValue = "desc") String sortDir,
		Authentication authentication
	) {
		PageResponse<FacilityResponse> result = facilityService.listFacilities(
			tenantId, active, facilityType, search, includeDeleted, page, size, sortBy, sortDir, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Facilities fetched", result));
	}

	@GetMapping("/{facilityId}")
	public ResponseEntity<ApiResponse<FacilityResponse>> getFacilityById(
		@PathVariable UUID tenantId,
		@PathVariable UUID facilityId,
		Authentication authentication
	) {
		FacilityResponse facility = facilityService.getFacilityById(tenantId, facilityId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Facility fetched", facility));
	}

	@PutMapping("/{facilityId}")
	public ResponseEntity<ApiResponse<FacilityResponse>> updateFacility(
		@PathVariable UUID tenantId,
		@PathVariable UUID facilityId,
		@Valid @RequestBody UpdateFacilityRequest request,
		Authentication authentication
	) {
		FacilityResponse updated = facilityService.updateFacility(tenantId, facilityId, request, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Facility updated successfully", updated));
	}

	@PatchMapping("/{facilityId}/status")
	public ResponseEntity<ApiResponse<FacilityResponse>> updateFacilityStatus(
		@PathVariable UUID tenantId,
		@PathVariable UUID facilityId,
		@Valid @RequestBody UpdateStatusRequest request,
		Authentication authentication
	) {
		FacilityResponse updated = facilityService.updateFacilityStatus(
			tenantId, facilityId, request.enabled(), authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Facility status updated", updated));
	}

	@DeleteMapping("/{facilityId}")
	public ResponseEntity<ApiResponse<Void>> deleteFacility(
		@PathVariable UUID tenantId,
		@PathVariable UUID facilityId,
		Authentication authentication
	) {
		facilityService.deleteFacility(tenantId, facilityId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Facility deleted", null));
	}
}

package com.discovery.healthcare.admin.controller;

import com.discovery.healthcare.admin.dto.request.PatchTenantBrandingRequest;
import com.discovery.healthcare.admin.dto.request.UpdateStatusRequest;
import com.discovery.healthcare.admin.dto.request.UpsertTenantBrandingRequest;
import com.discovery.healthcare.admin.dto.response.ApiResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.dto.response.TenantBrandingResponse;
import com.discovery.healthcare.admin.service.TenantBrandingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST endpoints for managing white-label company branding per hospital/provider tenant.
 */
@RestController
@RequestMapping("/api/v1/admin/branding")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
@RequiredArgsConstructor
public class TenantBrandingController {

	private final TenantBrandingService brandingService;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<TenantBrandingResponse>>> listBrandings(
		@RequestParam(required = false) Boolean active,
		@RequestParam(required = false) String tenantCode,
		@RequestParam(required = false) String search,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size,
		@RequestParam(defaultValue = "createdAt") String sortBy,
		@RequestParam(defaultValue = "desc") String sortDir,
		Authentication authentication
	) {
		PageResponse<TenantBrandingResponse> result = brandingService.listBrandings(
			active, tenantCode, search, page, size, sortBy, sortDir, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Tenant branding list fetched", result));
	}

	@GetMapping("/tenants/{tenantId}")
	public ResponseEntity<ApiResponse<TenantBrandingResponse>> getByTenantId(
		@PathVariable UUID tenantId,
		Authentication authentication
	) {
		TenantBrandingResponse response = brandingService.getByTenantId(tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Tenant branding fetched", response));
	}

	@GetMapping("/code/{tenantCode}")
	public ResponseEntity<ApiResponse<TenantBrandingResponse>> getByTenantCode(
		@PathVariable String tenantCode,
		Authentication authentication
	) {
		TenantBrandingResponse response = brandingService.getByTenantCode(tenantCode, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Tenant branding fetched", response));
	}

	@PutMapping("/tenants/{tenantId}")
	public ResponseEntity<ApiResponse<TenantBrandingResponse>> upsertByTenantId(
		@PathVariable UUID tenantId,
		@Valid @RequestBody UpsertTenantBrandingRequest request,
		Authentication authentication
	) {
		TenantBrandingResponse response = brandingService.upsertByTenantId(tenantId, request, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Tenant branding saved", response));
	}

	@PatchMapping("/tenants/{tenantId}")
	public ResponseEntity<ApiResponse<TenantBrandingResponse>> patchByTenantId(
		@PathVariable UUID tenantId,
		@Valid @RequestBody PatchTenantBrandingRequest request,
		Authentication authentication
	) {
		TenantBrandingResponse response = brandingService.patchByTenantId(tenantId, request, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Tenant branding updated", response));
	}

	@PatchMapping("/tenants/{tenantId}/status")
	public ResponseEntity<ApiResponse<TenantBrandingResponse>> updateStatus(
		@PathVariable UUID tenantId,
		@Valid @RequestBody UpdateStatusRequest request,
		Authentication authentication
	) {
		TenantBrandingResponse response = brandingService.updateStatus(tenantId, request.enabled(), authentication);
		return ResponseEntity.ok(ApiResponse.ok("Tenant branding status updated", response));
	}

	@DeleteMapping("/tenants/{tenantId}")
	@PreAuthorize("hasRole('SUPER_ADMIN')")
	public ResponseEntity<ApiResponse<Void>> deleteByTenantId(
		@PathVariable UUID tenantId,
		Authentication authentication
	) {
		brandingService.deleteByTenantId(tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Tenant branding deleted", null));
	}
}

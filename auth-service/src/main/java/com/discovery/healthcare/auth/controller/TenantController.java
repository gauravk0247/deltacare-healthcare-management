package com.discovery.healthcare.auth.controller;

import com.discovery.healthcare.auth.dto.request.CreateTenantRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminStatusRequest;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.dto.response.TenantResponse;
import com.discovery.healthcare.auth.service.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * SuperAdmin-only endpoints for onboarding and managing US healthcare provider tenants.
 */
@RestController
@RequestMapping("/api/v1/tenants")
@PreAuthorize("hasRole('SUPER_ADMIN')")
@RequiredArgsConstructor
public class TenantController {

	private final TenantService tenantService;

	@PostMapping
	public ResponseEntity<ApiResponse<TenantResponse>> createTenant(@Valid @RequestBody CreateTenantRequest request) {
		TenantResponse created = tenantService.createTenant(request);
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.ok("Healthcare provider tenant onboarded", created));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<TenantResponse>>> listTenants() {
		return ResponseEntity.ok(ApiResponse.ok("Tenants fetched", tenantService.listTenants()));
	}

	@GetMapping("/{tenantCode}")
	public ResponseEntity<ApiResponse<TenantResponse>> getTenantByCode(@PathVariable String tenantCode) {
		return ResponseEntity.ok(ApiResponse.ok("Tenant fetched", tenantService.getTenantByCode(tenantCode)));
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<ApiResponse<TenantResponse>> updateTenantStatus(
		@PathVariable UUID id,
		@Valid @RequestBody UpdateAdminStatusRequest request
	) {
		TenantResponse updated = tenantService.updateTenantStatus(id, request.enabled());
		return ResponseEntity.ok(ApiResponse.ok("Tenant status updated", updated));
	}
}

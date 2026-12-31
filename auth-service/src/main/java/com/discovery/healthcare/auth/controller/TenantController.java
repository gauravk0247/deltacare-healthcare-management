package com.discovery.healthcare.auth.controller;

import com.discovery.healthcare.auth.dto.request.CreateTenantRequest;
import com.discovery.healthcare.auth.dto.request.UpdateTenantRequest;
import com.discovery.healthcare.auth.dto.request.UpdateTenantStatusRequest;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.dto.response.TenantResponse;
import com.discovery.healthcare.auth.service.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * SuperAdmin-only endpoints for onboarding and managing US healthcare provider tenants.
 */
@RestController
@RequestMapping("/api/v1/company")
@PreAuthorize("hasRole('SUPER_ADMIN')")
@RequiredArgsConstructor
public class TenantController {

	private final TenantService tenantService;

	@PostMapping
	public ResponseEntity<ApiResponse<TenantResponse>> createTenant(
		@Valid @RequestBody CreateTenantRequest request,
		Authentication authentication
	) {
		TenantResponse created = tenantService.createTenant(request, authentication);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
			.path("/id/{id}")
			.buildAndExpand(created.id())
			.toUri();
		return ResponseEntity.created(location)
			.body(ApiResponse.ok("Healthcare provider tenant onboarded", created));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<TenantResponse>>> listTenants() {
		return ResponseEntity.ok(ApiResponse.ok("Tenants fetched", tenantService.listTenants()));
	}

	@GetMapping("/id/{id}")
	public ResponseEntity<ApiResponse<TenantResponse>> getTenantById(@PathVariable UUID id) {
		return ResponseEntity.ok(ApiResponse.ok("Tenant fetched", tenantService.getTenantById(id)));
	}

	@GetMapping("/{tenantCode}")
	public ResponseEntity<ApiResponse<TenantResponse>> getTenantByCode(@PathVariable String tenantCode) {
		return ResponseEntity.ok(ApiResponse.ok("Tenant fetched", tenantService.getTenantByCode(tenantCode)));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<TenantResponse>> updateTenant(
		@PathVariable UUID id,
		@Valid @RequestBody UpdateTenantRequest request
	) {
		TenantResponse updated = tenantService.updateTenant(id, request);
		return ResponseEntity.ok(ApiResponse.ok("Tenant updated successfully", updated));
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<ApiResponse<TenantResponse>> updateTenantStatus(
		@PathVariable UUID id,
		@Valid @RequestBody UpdateTenantStatusRequest request
	) {
		TenantResponse updated = tenantService.updateTenantStatus(id, request.enabled());
		return ResponseEntity.ok(ApiResponse.ok("Tenant status updated", updated));
	}
}

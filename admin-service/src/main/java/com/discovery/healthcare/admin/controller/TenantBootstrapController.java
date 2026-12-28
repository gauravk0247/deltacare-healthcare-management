package com.discovery.healthcare.admin.controller;

import com.discovery.healthcare.admin.dto.request.TenantBootstrapRequest;
import com.discovery.healthcare.admin.dto.response.ApiResponse;
import com.discovery.healthcare.admin.dto.response.TenantBootstrapResponse;
import com.discovery.healthcare.admin.service.TenantBootstrapService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Bootstraps white-label branding, auto-generated color panel, and default
 * {@code ADMIN}, {@code PROVIDER}, and {@code PATIENT} portals when a hospital tenant
 * is onboarded by {@code SUPER_ADMIN}.
 */
@RestController
@RequestMapping("/api/v1/admin/company/{tenantId}/bootstrap")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
@RequiredArgsConstructor
public class TenantBootstrapController {

	private final TenantBootstrapService bootstrapService;

	@PostMapping
	public ResponseEntity<ApiResponse<TenantBootstrapResponse>> bootstrapTenant(
		@PathVariable UUID tenantId,
		@Valid @RequestBody(required = false) TenantBootstrapRequest request,
		Authentication authentication
	) {
		TenantBootstrapResponse response = bootstrapService.bootstrapTenant(tenantId, request, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Tenant white-label branding and portals bootstrapped", response));
	}
}

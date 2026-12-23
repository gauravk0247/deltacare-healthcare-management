package com.discovery.healthcare.admin.controller;

import com.discovery.healthcare.admin.dto.request.UpdateStatusRequest;
import com.discovery.healthcare.admin.dto.request.UpsertPortalConfigRequest;
import com.discovery.healthcare.admin.dto.response.ApiResponse;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.entity.PortalType;
import com.discovery.healthcare.admin.service.TenantPortalConfigService;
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

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for configuring each tenant's {@code ADMIN}, {@code PROVIDER}, and {@code PATIENT} portals.
 */
@RestController
@RequestMapping("/api/v1/admin/tenants/{tenantId}/portals")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
@RequiredArgsConstructor
public class TenantPortalConfigController {

	private final TenantPortalConfigService portalConfigService;

	@GetMapping
	public ResponseEntity<ApiResponse<List<TenantPortalConfigResponse>>> listPortals(
		@PathVariable UUID tenantId,
		Authentication authentication
	) {
		List<TenantPortalConfigResponse> portals = portalConfigService.getPortalsByTenantId(tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Tenant portal configurations fetched", portals));
	}

	@GetMapping("/{portalType}")
	public ResponseEntity<ApiResponse<TenantPortalConfigResponse>> getPortal(
		@PathVariable UUID tenantId,
		@PathVariable PortalType portalType,
		Authentication authentication
	) {
		TenantPortalConfigResponse portal = portalConfigService.getPortalByTenantIdAndType(
			tenantId, portalType, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Portal configuration fetched", portal));
	}

	@PutMapping("/{portalType}")
	public ResponseEntity<ApiResponse<TenantPortalConfigResponse>> upsertPortal(
		@PathVariable UUID tenantId,
		@PathVariable PortalType portalType,
		@Valid @RequestBody UpsertPortalConfigRequest request,
		Authentication authentication
	) {
		TenantPortalConfigResponse saved = portalConfigService.upsertPortal(
			tenantId, portalType, request, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Portal configuration saved", saved));
	}

	@PatchMapping("/{portalType}/status")
	public ResponseEntity<ApiResponse<TenantPortalConfigResponse>> updatePortalStatus(
		@PathVariable UUID tenantId,
		@PathVariable PortalType portalType,
		@Valid @RequestBody UpdateStatusRequest request,
		Authentication authentication
	) {
		TenantPortalConfigResponse updated = portalConfigService.updatePortalStatus(
			tenantId, portalType, request.enabled(), authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Portal status updated", updated));
	}

	@PostMapping("/initialize")
	public ResponseEntity<ApiResponse<List<TenantPortalConfigResponse>>> initializeDefaultPortals(
		@PathVariable UUID tenantId,
		Authentication authentication
	) {
		List<TenantPortalConfigResponse> portals = portalConfigService.initializeDefaultPortals(
			tenantId, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Default tenant portals initialized", portals));
	}
}

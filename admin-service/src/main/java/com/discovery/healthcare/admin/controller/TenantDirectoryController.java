package com.discovery.healthcare.admin.controller;

import com.discovery.healthcare.admin.dto.response.ApiResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.dto.response.TenantOverviewResponse;
import com.discovery.healthcare.admin.dto.response.TenantSummaryResponse;
import com.discovery.healthcare.admin.service.TenantDirectoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Fast read-only directory and aggregated overview APIs for the SuperAdmin and Admin UIs.
 * Company creation and lifecycle mutations remain owned by {@code auth-service} ({@code /api/v1/company/**}).
 */
@RestController
@RequestMapping("/api/v1/admin/company")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
@RequiredArgsConstructor
public class TenantDirectoryController {

	private final TenantDirectoryService tenantDirectoryService;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<TenantSummaryResponse>>> listTenants(
		@RequestParam(required = false) Boolean active,
		@RequestParam(required = false) String search,
		@RequestParam(defaultValue = "false") boolean includePlatform,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size,
		@RequestParam(defaultValue = "createdAt") String sortBy,
		@RequestParam(defaultValue = "desc") String sortDir,
		Authentication authentication
	) {
		PageResponse<TenantSummaryResponse> result = tenantDirectoryService.listTenants(
			active, search, includePlatform, page, size, sortBy, sortDir, authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Tenants directory fetched", result));
	}

	@GetMapping("/{tenantId}/overview")
	public ResponseEntity<ApiResponse<TenantOverviewResponse>> getTenantOverview(
		@PathVariable UUID tenantId,
		Authentication authentication
	) {
		TenantOverviewResponse overview = tenantDirectoryService.getTenantOverview(tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Tenant overview fetched", overview));
	}

	@GetMapping("/code/{tenantCode}/overview")
	public ResponseEntity<ApiResponse<TenantOverviewResponse>> getTenantOverviewByCode(
		@PathVariable String tenantCode,
		Authentication authentication
	) {
		TenantOverviewResponse overview = tenantDirectoryService.getTenantOverviewByCode(tenantCode, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Tenant overview fetched", overview));
	}
}

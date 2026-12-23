package com.discovery.healthcare.admin.controller;

import com.discovery.healthcare.admin.dto.response.ApiResponse;
import com.discovery.healthcare.admin.dto.response.BulkMigrationResponse;
import com.discovery.healthcare.admin.dto.response.MigrationHistoryResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.dto.response.TenantMigrationResponse;
import com.discovery.healthcare.admin.entity.MigrationStatus;
import com.discovery.healthcare.admin.service.LiquibaseMigrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Administrative endpoints to execute centralized Liquibase schema migrations across
 * all tenants synchronously or for a single tenant specified by UUID, and to inspect
 * migration execution history.
 */
@RestController
@RequestMapping("/api/v1/admin/migrations")
@PreAuthorize("hasRole('SUPER_ADMIN')")
@RequiredArgsConstructor
public class MigrationController {

	private final LiquibaseMigrationService migrationService;

	@PostMapping("/apply-all")
	public ResponseEntity<ApiResponse<BulkMigrationResponse>> applyAll(
		@RequestParam(defaultValue = "false") boolean includeInactive
	) {
		BulkMigrationResponse response = migrationService.applyAll(includeInactive);
		return ResponseEntity.ok(ApiResponse.ok("Liquibase sync executed for platform and tenants", response));
	}

	@PostMapping("/tenants/{tenantId}/apply")
	public ResponseEntity<ApiResponse<TenantMigrationResponse>> applyForTenant(
		@PathVariable UUID tenantId,
		@RequestParam(defaultValue = "false") boolean force
	) {
		TenantMigrationResponse response = migrationService.applyForTenant(tenantId, force);
		return ResponseEntity.ok(ApiResponse.ok("Liquibase migration executed for tenant", response));
	}

	@GetMapping("/history")
	public ResponseEntity<ApiResponse<PageResponse<MigrationHistoryResponse>>> listHistory(
		@RequestParam(required = false) UUID tenantId,
		@RequestParam(required = false) MigrationStatus status,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		PageResponse<MigrationHistoryResponse> history = migrationService.listHistory(tenantId, status, page, size);
		return ResponseEntity.ok(ApiResponse.ok("Migration history fetched", history));
	}

	@GetMapping("/history/{id}")
	public ResponseEntity<ApiResponse<MigrationHistoryResponse>> getHistoryById(@PathVariable UUID id) {
		MigrationHistoryResponse record = migrationService.getHistoryById(id);
		return ResponseEntity.ok(ApiResponse.ok("Migration history record fetched", record));
	}

	@GetMapping("/tenants/{tenantId}/history")
	public ResponseEntity<ApiResponse<PageResponse<MigrationHistoryResponse>>> listTenantHistory(
		@PathVariable UUID tenantId,
		@RequestParam(required = false) MigrationStatus status,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		PageResponse<MigrationHistoryResponse> history = migrationService.listHistory(tenantId, status, page, size);
		return ResponseEntity.ok(ApiResponse.ok("Tenant migration history fetched", history));
	}
}

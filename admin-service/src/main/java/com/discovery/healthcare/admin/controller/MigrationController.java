package com.discovery.healthcare.admin.controller;

import com.discovery.healthcare.admin.dto.response.ApiResponse;
import com.discovery.healthcare.admin.dto.response.BulkMigrationResponse;
import com.discovery.healthcare.admin.dto.response.TenantMigrationResponse;
import com.discovery.healthcare.admin.service.LiquibaseMigrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Administrative endpoints to execute centralized Liquibase schema migrations across
 * all tenants synchronously or for a single tenant specified by UUID.
 */
@RestController
@RequestMapping("/api/v1/admin/migrations")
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
}

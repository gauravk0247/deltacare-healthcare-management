package com.discovery.healthcare.admin.service;

import com.discovery.healthcare.admin.dto.response.BulkMigrationResponse;
import com.discovery.healthcare.admin.dto.response.MigrationHistoryResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.dto.response.TenantMigrationResponse;
import com.discovery.healthcare.admin.entity.MigrationStatus;

import java.util.UUID;

/**
 * Orchestrates centralized Liquibase schema migrations across the platform and individual tenants.
 */
public interface LiquibaseMigrationService {

	/**
	 * Synchronously applies platform migrations and tenant-scoped migrations across all matching tenants.
	 */
	BulkMigrationResponse applyAll(boolean includeInactive);

	/**
	 * Synchronously applies Liquibase migrations for a single tenant identified by its UUID.
	 */
	TenantMigrationResponse applyForTenant(UUID tenantId, boolean force);

	/**
	 * Lists migration execution history records with optional tenant and status filters.
	 */
	PageResponse<MigrationHistoryResponse> listHistory(UUID tenantId, MigrationStatus status, int page, int size);

	/**
	 * Fetches a single migration history record by UUID.
	 */
	MigrationHistoryResponse getHistoryById(UUID id);
}

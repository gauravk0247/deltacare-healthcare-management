package com.discovery.healthcare.admin.service;

import com.discovery.healthcare.admin.dto.response.BulkMigrationResponse;
import com.discovery.healthcare.admin.dto.response.TenantMigrationResponse;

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
}

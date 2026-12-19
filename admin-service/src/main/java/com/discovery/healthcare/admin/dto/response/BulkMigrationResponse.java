package com.discovery.healthcare.admin.dto.response;

import java.time.Instant;
import java.util.List;

/**
 * Aggregated result of synchronously applying Liquibase migrations across platform and all tenants.
 */
public record BulkMigrationResponse(
	String strategy,
	String masterChangelog,
	String tenantChangelog,
	TenantMigrationResponse platformResult,
	int totalTenants,
	int succeededCount,
	int upToDateCount,
	int failedCount,
	long durationMs,
	Instant executedAt,
	List<TenantMigrationResponse> tenantResults
) {
}

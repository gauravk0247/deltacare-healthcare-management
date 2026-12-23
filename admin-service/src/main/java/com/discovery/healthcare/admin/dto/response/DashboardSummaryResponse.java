package com.discovery.healthcare.admin.dto.response;

import java.util.Map;

/**
 * Aggregated KPI summary for the SuperAdmin platform dashboard.
 */
public record DashboardSummaryResponse(
	long totalTenants,
	long activeTenants,
	long inactiveTenants,
	long brandedTenants,
	long totalFacilities,
	long activeFacilities,
	Map<String, Long> enabledPortalsByType,
	long successfulMigrations,
	long upToDateMigrations,
	long failedMigrations
) {
}

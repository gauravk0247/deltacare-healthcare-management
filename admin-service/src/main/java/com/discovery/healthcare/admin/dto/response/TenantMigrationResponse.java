package com.discovery.healthcare.admin.dto.response;

import com.discovery.healthcare.admin.entity.MigrationStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

/**
 * Result of running Liquibase migrations for either the platform schema or a single tenant.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TenantMigrationResponse(
	UUID tenantId,
	String tenantCode,
	String organizationName,
	String targetSchema,
	String strategy,
	String changelogPath,
	int appliedChangesets,
	MigrationStatus status,
	long durationMs,
	Instant executedAt,
	String errorMessage
) {
}

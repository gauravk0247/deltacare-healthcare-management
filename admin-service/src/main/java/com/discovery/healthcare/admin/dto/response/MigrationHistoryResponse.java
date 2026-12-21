package com.discovery.healthcare.admin.dto.response;

import com.discovery.healthcare.admin.entity.MigrationStatus;
import com.discovery.healthcare.admin.entity.TenantMigrationHistory;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

/**
 * Read model for persisted Liquibase migration execution history records.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MigrationHistoryResponse(
	UUID id,
	UUID tenantId,
	String tenantCode,
	String targetSchema,
	String strategy,
	String changelogPath,
	int appliedChangesets,
	MigrationStatus status,
	String errorMessage,
	long durationMs,
	Instant executedAt
) {
	public static MigrationHistoryResponse from(TenantMigrationHistory entity) {
		return new MigrationHistoryResponse(
			entity.getId(),
			entity.getTenantId(),
			entity.getTenantCode(),
			entity.getTargetSchema(),
			entity.getStrategy(),
			entity.getChangelogPath(),
			entity.getAppliedChangesets(),
			entity.getStatus(),
			entity.getErrorMessage(),
			entity.getDurationMs(),
			entity.getExecutedAt()
		);
	}
}

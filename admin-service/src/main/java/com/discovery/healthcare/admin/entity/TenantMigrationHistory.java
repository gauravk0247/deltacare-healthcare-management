package com.discovery.healthcare.admin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Audit record for each Liquibase migration execution performed by admin-service.
 */
@Entity
@Table(name = "tenant_migration_history")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantMigrationHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "tenant_id")
	private UUID tenantId;

	@Column(name = "tenant_code", length = 64)
	private String tenantCode;

	@Column(name = "target_schema", nullable = false, length = 128)
	private String targetSchema;

	@Column(nullable = false, length = 32)
	private String strategy;

	@Column(name = "changelog_path", nullable = false, length = 255)
	private String changelogPath;

	@Column(name = "applied_changesets", nullable = false)
	private int appliedChangesets;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private MigrationStatus status;

	@Column(name = "error_message", length = 2000)
	private String errorMessage;

	@Column(name = "duration_ms", nullable = false)
	private long durationMs;

	@Column(name = "executed_at", nullable = false)
	private Instant executedAt;
}

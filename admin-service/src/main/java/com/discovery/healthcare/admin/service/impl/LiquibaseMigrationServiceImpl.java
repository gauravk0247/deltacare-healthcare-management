package com.discovery.healthcare.admin.service.impl;

import com.discovery.healthcare.admin.config.LiquibaseMigrationProperties;
import com.discovery.healthcare.admin.config.LiquibaseMigrationProperties.TenantStrategy;
import com.discovery.healthcare.admin.dto.response.BulkMigrationResponse;
import com.discovery.healthcare.admin.dto.response.MigrationHistoryResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.dto.response.TenantMigrationResponse;
import com.discovery.healthcare.admin.entity.MigrationStatus;
import com.discovery.healthcare.admin.entity.TenantMigrationHistory;
import com.discovery.healthcare.admin.entity.TenantRecord;
import com.discovery.healthcare.admin.exception.MigrationConflictException;
import com.discovery.healthcare.admin.exception.MigrationExecutionException;
import com.discovery.healthcare.admin.exception.ResourceNotFoundException;
import com.discovery.healthcare.admin.mapper.MigrationHistoryMapper;
import com.discovery.healthcare.admin.repository.TenantMigrationHistoryRepository;
import com.discovery.healthcare.admin.repository.TenantRecordRepository;
import com.discovery.healthcare.admin.service.LiquibaseMigrationService;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.changelog.ChangeSet;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.exception.LiquibaseException;
import liquibase.resource.ClassLoaderResourceAccessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;

/**
 * Executes centralized Liquibase changelogs synchronously across all services and tenants.
 * Supports both shared-schema {@code @TenantId} discriminator mode and schema-per-tenant mode.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LiquibaseMigrationServiceImpl implements LiquibaseMigrationService {

	private static final Pattern SAFE_SCHEMA_IDENTIFIER = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_]{0,62}$");
	private static final int MAX_ERROR_LENGTH = 2000;
	private static final String PLATFORM_TENANT_CODE = "PLATFORM";

	private final DataSource dataSource;
	private final LiquibaseMigrationProperties properties;
	private final TenantRecordRepository tenantRecordRepository;
	private final TenantMigrationHistoryRepository migrationHistoryRepository;
	private final MigrationHistoryMapper migrationHistoryMapper;

	private final ReentrantLock migrationLock = new ReentrantLock();

	@Override
	public BulkMigrationResponse applyAll(boolean includeInactive) {
		migrationLock.lock();
		try {
			Instant startedAt = Instant.now();
			long startNanos = System.nanoTime();

			String masterPath = normalizeClasspathPath(properties.masterChangelog());
			String tenantPath = normalizeClasspathPath(properties.tenantChangelog());
			String strategyName = properties.tenantStrategy().name();

			// 1. Apply platform/master changelog first so core tables exist before tenant lookup.
			TenantMigrationResponse platformResult = executeMigration(
				null,
				null,
				null,
				properties.defaultSchema(),
				masterPath,
				Map.of(),
				false
			);

			List<TenantRecord> tenants = (includeInactive
				? tenantRecordRepository.findAllByOrderByCreatedAtAsc()
				: tenantRecordRepository.findAllByActiveTrueOrderByCreatedAtAsc())
				.stream()
				.filter(tenant -> !PLATFORM_TENANT_CODE.equalsIgnoreCase(tenant.getTenantCode()))
				.toList();

			List<TenantMigrationResponse> tenantResults = new ArrayList<>(tenants.size());
			int succeeded = 0;
			int upToDate = 0;
			int failed = 0;

			for (TenantRecord tenant : tenants) {
				TenantMigrationResponse result = runForTenantRecord(tenant, tenantPath);
				tenantResults.add(result);
				switch (result.status()) {
					case SUCCESS -> succeeded++;
					case UP_TO_DATE -> upToDate++;
					case FAILED -> failed++;
					case SKIPPED -> { }
				}
			}

			long totalDurationMs = elapsedMillis(startNanos);
			log.info(
				"Bulk Liquibase sync completed in {} ms (strategy={}, platform={}, tenants={}, succeeded={}, upToDate={}, failed={})",
				totalDurationMs, strategyName, platformResult.status(), tenants.size(), succeeded, upToDate, failed
			);

			return new BulkMigrationResponse(
				strategyName,
				masterPath,
				tenantPath,
				platformResult,
				tenants.size(),
				succeeded,
				upToDate,
				failed,
				totalDurationMs,
				startedAt,
				tenantResults
			);
		} finally {
			migrationLock.unlock();
		}
	}

	@Override
	public TenantMigrationResponse applyForTenant(UUID tenantId, boolean force) {
		migrationLock.lock();
		try {
			TenantRecord tenant = tenantRecordRepository.findById(tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found for id: " + tenantId));

			if (!tenant.isActive() && !force) {
				throw new MigrationConflictException(
					"Tenant '" + tenant.getTenantCode() + "' (" + tenantId + ") is inactive. Pass force=true to migrate it."
				);
			}

			String tenantPath = normalizeClasspathPath(properties.tenantChangelog());
			TenantMigrationResponse result = runForTenantRecord(tenant, tenantPath);
			if (result.status() == MigrationStatus.FAILED) {
				throw new MigrationExecutionException(
					"Liquibase migration failed for tenant '" + tenant.getTenantCode() + "': " + result.errorMessage(),
					null
				);
			}
			return result;
		} finally {
			migrationLock.unlock();
		}
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<MigrationHistoryResponse> listHistory(UUID tenantId, MigrationStatus status, int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);
		Pageable pageable = PageRequest.of(safePage, safeSize);

		Page<TenantMigrationHistory> historyPage;
		if (tenantId != null && status != null) {
			historyPage = migrationHistoryRepository.findAllByTenantIdAndStatusOrderByExecutedAtDesc(tenantId, status, pageable);
		} else if (tenantId != null) {
			historyPage = migrationHistoryRepository.findAllByTenantIdOrderByExecutedAtDesc(tenantId, pageable);
		} else if (status != null) {
			historyPage = migrationHistoryRepository.findAllByStatusOrderByExecutedAtDesc(status, pageable);
		} else {
			historyPage = migrationHistoryRepository.findAllByOrderByExecutedAtDesc(pageable);
		}

		return PageResponse.from(historyPage.map(migrationHistoryMapper::toDto));
	}

	@Override
	@Transactional(readOnly = true)
	public MigrationHistoryResponse getHistoryById(UUID id) {
		TenantMigrationHistory history = migrationHistoryRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Migration history record not found for id: " + id));
		return migrationHistoryMapper.toDto(history);
	}

	private TenantMigrationResponse runForTenantRecord(TenantRecord tenant, String tenantChangelogPath) {
		boolean isPlatformTenant = PLATFORM_TENANT_CODE.equalsIgnoreCase(tenant.getTenantCode());
		boolean schemaMode = !isPlatformTenant && properties.tenantStrategy() == TenantStrategy.SCHEMA;
		String targetSchema = schemaMode
			? buildTenantSchemaName(tenant.getTenantCode())
			: properties.defaultSchema();

		Map<String, Object> parameters = new LinkedHashMap<>();
		parameters.put("tenant_uuid", tenant.getId().toString());
		parameters.put("tenant_id", tenant.getTenantCode());
		parameters.put("tenant_code", tenant.getTenantCode());

		return executeMigration(
			tenant.getId(),
			tenant.getTenantCode(),
			tenant.getOrganizationName(),
			targetSchema,
			tenantChangelogPath,
			parameters,
			schemaMode
		);
	}

	private TenantMigrationResponse executeMigration(
		UUID tenantId,
		String tenantCode,
		String organizationName,
		String targetSchema,
		String changelogPath,
		Map<String, Object> parameters,
		boolean createSchemaIfMissing
	) {
		Instant executedAt = Instant.now();
		long startNanos = System.nanoTime();
		String strategyName = properties.tenantStrategy().name();

		int appliedChangesets = 0;
		MigrationStatus status;
		String errorMessage = null;

		try (Connection connection = dataSource.getConnection()) {
			validateSchemaIdentifier(targetSchema);
			if (createSchemaIfMissing) {
				ensureSchemaExists(connection, targetSchema);
			}

			Database database = DatabaseFactory.getInstance()
				.findCorrectDatabaseImplementation(new JdbcConnection(connection));
			database.setDefaultSchemaName(targetSchema);
			database.setLiquibaseSchemaName(targetSchema);

			try (Liquibase liquibase = new Liquibase(
				changelogPath,
				new ClassLoaderResourceAccessor(),
				database
			)) {
				for (Map.Entry<String, Object> entry : parameters.entrySet()) {
					liquibase.setChangeLogParameter(entry.getKey(), entry.getValue());
				}

				Contexts contexts = new Contexts();
				LabelExpression labels = new LabelExpression();
				List<ChangeSet> unrun = liquibase.listUnrunChangeSets(contexts, labels);
				appliedChangesets = unrun.size();

				if (appliedChangesets == 0) {
					status = MigrationStatus.UP_TO_DATE;
				} else {
					liquibase.update(contexts, labels);
					status = MigrationStatus.SUCCESS;
				}
			}
		} catch (SQLException | LiquibaseException | RuntimeException ex) {
			status = MigrationStatus.FAILED;
			errorMessage = truncate(ex.getMessage(), MAX_ERROR_LENGTH);
			log.error(
				"Liquibase migration failed (tenantId={}, tenantCode={}, schema={}, changelog={}): {}",
				tenantId, tenantCode, targetSchema, changelogPath, errorMessage, ex
			);
		}

		long durationMs = elapsedMillis(startNanos);
		recordHistory(
			tenantId,
			tenantCode,
			targetSchema,
			strategyName,
			changelogPath,
			appliedChangesets,
			status,
			errorMessage,
			durationMs,
			executedAt
		);

		return new TenantMigrationResponse(
			tenantId,
			tenantCode,
			organizationName,
			targetSchema,
			strategyName,
			changelogPath,
			appliedChangesets,
			status,
			durationMs,
			executedAt,
			errorMessage
		);
	}

	private void recordHistory(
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
		try {
			TenantMigrationHistory history = TenantMigrationHistory.builder()
				.tenantId(tenantId)
				.tenantCode(tenantCode)
				.targetSchema(targetSchema)
				.strategy(strategy)
				.changelogPath(changelogPath)
				.appliedChangesets(appliedChangesets)
				.status(status)
				.errorMessage(errorMessage)
				.durationMs(durationMs)
				.executedAt(executedAt)
				.build();
			migrationHistoryRepository.save(history);
		} catch (RuntimeException ex) {
			log.warn("Could not persist tenant_migration_history record for schema '{}': {}", targetSchema, ex.getMessage());
		}
	}

	private String buildTenantSchemaName(String tenantCode) {
		String sanitized = tenantCode.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
		sanitized = sanitized.replaceAll("^_+|_+$", "");
		String prefix = properties.tenantSchemaPrefix().toLowerCase(Locale.ROOT);
		String schemaName = prefix + sanitized;
		validateSchemaIdentifier(schemaName);
		return schemaName;
	}

	private void validateSchemaIdentifier(String schemaName) {
		if (schemaName == null || !SAFE_SCHEMA_IDENTIFIER.matcher(schemaName).matches()) {
			throw new IllegalArgumentException("Invalid database schema identifier: " + schemaName);
		}
	}

	private void ensureSchemaExists(Connection connection, String schemaName) throws SQLException {
		try (Statement statement = connection.createStatement()) {
			statement.execute("CREATE SCHEMA IF NOT EXISTS " + schemaName);
		}
	}

	private String normalizeClasspathPath(String rawPath) {
		if (rawPath == null || rawPath.isBlank()) {
			throw new IllegalArgumentException("Liquibase changelog path must not be blank");
		}
		String trimmed = rawPath.trim();
		if (trimmed.startsWith("classpath:")) {
			trimmed = trimmed.substring("classpath:".length());
		}
		while (trimmed.startsWith("/")) {
			trimmed = trimmed.substring(1);
		}
		return trimmed;
	}

	private long elapsedMillis(long startNanos) {
		return (System.nanoTime() - startNanos) / 1_000_000L;
	}

	private String truncate(String value, int maxLength) {
		if (value == null) {
			return "Unknown migration error";
		}
		return value.length() <= maxLength ? value : value.substring(0, maxLength);
	}
}

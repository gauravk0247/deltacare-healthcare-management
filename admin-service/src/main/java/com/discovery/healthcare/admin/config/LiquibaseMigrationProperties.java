package com.discovery.healthcare.admin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties governing centralized Liquibase execution across DeltaCare services.
 */
@ConfigurationProperties(prefix = "app.liquibase")
public record LiquibaseMigrationProperties(
	TenantStrategy tenantStrategy,
	String masterChangelog,
	String tenantChangelog,
	String defaultSchema,
	String tenantSchemaPrefix
) {

	public LiquibaseMigrationProperties {
		if (tenantStrategy == null) {
			tenantStrategy = TenantStrategy.DISCRIMINATOR;
		}
		if (masterChangelog == null || masterChangelog.isBlank()) {
			masterChangelog = "classpath:db/changelog/db.changelog-master.yaml";
		}
		if (tenantChangelog == null || tenantChangelog.isBlank()) {
			tenantChangelog = "classpath:db/changelog/db.changelog-tenant.yaml";
		}
		if (defaultSchema == null || defaultSchema.isBlank()) {
			defaultSchema = "public";
		}
		if (tenantSchemaPrefix == null || tenantSchemaPrefix.isBlank()) {
			tenantSchemaPrefix = "tenant_";
		}
	}

	public enum TenantStrategy {
		DISCRIMINATOR,
		SCHEMA
	}
}

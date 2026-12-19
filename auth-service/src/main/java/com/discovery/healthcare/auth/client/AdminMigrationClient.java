package com.discovery.healthcare.auth.client;

import java.util.UUID;

/**
 * Synchronous inter-service client for invoking {@code admin-service} Liquibase migrations.
 */
public interface AdminMigrationClient {

	TenantSchemaProvisionResult provisionTenantSchema(UUID tenantId, String tenantCode);
}

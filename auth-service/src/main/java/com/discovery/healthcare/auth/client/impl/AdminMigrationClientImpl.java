package com.discovery.healthcare.auth.client.impl;

import com.discovery.healthcare.auth.client.AdminMigrationClient;
import com.discovery.healthcare.auth.client.TenantSchemaProvisionResult;
import com.discovery.healthcare.auth.client.feign.AdminMigrationFeignClient;
import com.discovery.healthcare.auth.config.ServiceClientProperties;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.exception.ExternalAuthProviderException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Calls {@code admin-service} via Spring Cloud OpenFeign and Eureka service discovery
 * to create and migrate a newly onboarded hospital/provider tenant's dedicated PostgreSQL schema.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminMigrationClientImpl implements AdminMigrationClient {

	private final AdminMigrationFeignClient adminMigrationFeignClient;
	private final ServiceClientProperties properties;

	@Override
	public TenantSchemaProvisionResult provisionTenantSchema(UUID tenantId, String tenantCode) {
		try {
			ApiResponse<TenantSchemaProvisionResult> response =
				adminMigrationFeignClient.applyForTenant(tenantId, false, tenantCode);

			if (response == null || response.data() == null) {
				String message = "Empty response from admin-service while provisioning schema for tenant: " + tenantCode;
				return handleFailure(tenantId, tenantCode, message, null);
			}

			TenantSchemaProvisionResult result = response.data();
			log.info(
				"Provisioned schema '{}' for tenant '{}' ({}) via admin-service Feign client (status={}, appliedChangesets={})",
				result.targetSchema(), tenantCode, tenantId, result.status(), result.appliedChangesets()
			);
			return result;
		} catch (RuntimeException ex) {
			return handleFailure(tenantId, tenantCode, ex.getMessage(), ex);
		}
	}

	private TenantSchemaProvisionResult handleFailure(UUID tenantId, String tenantCode, String message, Throwable cause) {
		log.error(
			"Failed to provision schema for tenant '{}' ({}) via admin-service Feign client: {}",
			tenantCode, tenantId, message, cause
		);
		if (properties.failOnSchemaProvisionError()) {
			throw new ExternalAuthProviderException("Failed to provision tenant schema via admin-service: " + message, cause);
		}
		return new TenantSchemaProvisionResult(null, "FAILED", 0, message);
	}
}

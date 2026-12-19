package com.discovery.healthcare.auth.client.impl;

import com.discovery.healthcare.auth.client.AdminMigrationClient;
import com.discovery.healthcare.auth.client.TenantSchemaProvisionResult;
import com.discovery.healthcare.auth.config.ServiceClientProperties;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.exception.ExternalAuthProviderException;
import com.discovery.healthcare.auth.tenant.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

/**
 * Calls {@code admin-service} via Eureka service discovery to create and migrate a newly
 * onboarded hospital/provider tenant's dedicated PostgreSQL schema.
 */
@Slf4j
@Component
public class AdminMigrationClientImpl implements AdminMigrationClient {

	private static final ParameterizedTypeReference<ApiResponse<TenantSchemaProvisionResult>> RESPONSE_TYPE =
		new ParameterizedTypeReference<>() { };

	private final RestClient adminServiceRestClient;
	private final ServiceClientProperties properties;

	public AdminMigrationClientImpl(
		@Qualifier("adminServiceRestClient") RestClient adminServiceRestClient,
		ServiceClientProperties properties
	) {
		this.adminServiceRestClient = adminServiceRestClient;
		this.properties = properties;
	}

	@Override
	public TenantSchemaProvisionResult provisionTenantSchema(UUID tenantId, String tenantCode) {
		try {
			ApiResponse<TenantSchemaProvisionResult> response = adminServiceRestClient.post()
				.uri("/api/v1/admin/migrations/tenants/{tenantId}/apply", tenantId)
				.header(TenantContext.TENANT_HEADER, tenantCode)
				.retrieve()
				.body(RESPONSE_TYPE);

			if (response == null || response.data() == null) {
				String message = "Empty response from admin-service while provisioning schema for tenant: " + tenantCode;
				return handleFailure(tenantId, tenantCode, message, null);
			}

			TenantSchemaProvisionResult result = response.data();
			log.info(
				"Provisioned schema '{}' for tenant '{}' ({}) via admin-service (status={}, appliedChangesets={})",
				result.targetSchema(), tenantCode, tenantId, result.status(), result.appliedChangesets()
			);
			return result;
		} catch (RuntimeException ex) {
			return handleFailure(tenantId, tenantCode, ex.getMessage(), ex);
		}
	}

	private TenantSchemaProvisionResult handleFailure(UUID tenantId, String tenantCode, String message, Throwable cause) {
		log.error(
			"Failed to provision schema for tenant '{}' ({}) via admin-service: {}",
			tenantCode, tenantId, message, cause
		);
		if (properties.failOnSchemaProvisionError()) {
			throw new ExternalAuthProviderException("Failed to provision tenant schema via admin-service: " + message, cause);
		}
		return new TenantSchemaProvisionResult(null, "FAILED", 0, message);
	}
}

package com.discovery.healthcare.auth.mapper;

import com.discovery.healthcare.auth.client.TenantSchemaProvisionResult;
import com.discovery.healthcare.auth.dto.response.TenantResponse;
import com.discovery.healthcare.auth.entity.Tenant;
import org.springframework.stereotype.Component;

/**
 * Maps {@link Tenant} entities to {@link TenantResponse} DTOs.
 */
@Component
public class TenantMapper {

	public TenantResponse toResponse(Tenant tenant) {
		return toResponse(tenant, null);
	}

	public TenantResponse toResponse(Tenant tenant, TenantSchemaProvisionResult schemaResult) {
		return new TenantResponse(
			tenant.getId(),
			tenant.getTenantCode(),
			tenant.getOrganizationName(),
			tenant.getDomain(),
			tenant.getNpiNumber(),
			tenant.getStateCode(),
			tenant.getContactEmail(),
			tenant.getKeycloakOrgId(),
			tenant.getKeycloakRealm(),
			tenant.isActive(),
			tenant.getCreatedAt(),
			tenant.getUpdatedAt(),
			schemaResult != null ? schemaResult.targetSchema() : null,
			schemaResult != null ? schemaResult.status() : null
		);
	}
}

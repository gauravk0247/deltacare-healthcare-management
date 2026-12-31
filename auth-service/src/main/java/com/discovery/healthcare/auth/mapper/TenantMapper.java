package com.discovery.healthcare.auth.mapper;

import com.discovery.healthcare.auth.client.TenantBootstrapResult;
import com.discovery.healthcare.auth.client.TenantSchemaProvisionResult;
import com.discovery.healthcare.auth.dto.response.TenantResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.entity.Tenant;
import org.springframework.stereotype.Component;

/**
 * Maps {@link Tenant} entities to {@link TenantResponse} DTOs.
 */
@Component
public class TenantMapper {

	public TenantResponse toResponse(Tenant tenant) {
		return toResponse(tenant, null, null, null);
	}

	public TenantResponse toResponse(Tenant tenant, TenantSchemaProvisionResult schemaResult) {
		return toResponse(tenant, schemaResult, null, null);
	}

	public TenantResponse toResponse(
		Tenant tenant,
		TenantSchemaProvisionResult schemaResult,
		TenantBootstrapResult bootstrapResult
	) {
		return toResponse(tenant, schemaResult, bootstrapResult, null);
	}

	public TenantResponse toResponse(
		Tenant tenant,
		TenantSchemaProvisionResult schemaResult,
		TenantBootstrapResult bootstrapResult,
		UserResponse initialAdmin
	) {
		TenantBootstrapResult.BrandingSummary branding = bootstrapResult != null ? bootstrapResult.branding() : null;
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
			schemaResult != null ? schemaResult.status() : null,
			bootstrapResult != null ? (bootstrapResult.brandingCreated() || bootstrapResult.errorMessage() == null) : null,
			bootstrapResult != null && bootstrapResult.portals() != null ? bootstrapResult.portals().size() : null,
			branding != null ? branding.themePreset() : null,
			branding != null ? branding.primaryColor() : null,
			branding != null ? branding.secondaryColor() : null,
			branding != null ? branding.accentColor() : null,
			branding != null ? branding.colorPalette() : null,
			initialAdmin
		);
	}
}

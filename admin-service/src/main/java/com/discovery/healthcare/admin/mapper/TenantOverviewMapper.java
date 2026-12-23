package com.discovery.healthcare.admin.mapper;

import com.discovery.healthcare.admin.dto.response.MigrationHistoryResponse;
import com.discovery.healthcare.admin.dto.response.TenantBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantOverviewResponse;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.dto.response.TenantSummaryResponse;
import com.discovery.healthcare.admin.entity.TenantBranding;
import com.discovery.healthcare.admin.entity.TenantMigrationHistory;
import com.discovery.healthcare.admin.entity.TenantRecord;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Aggregates tenant metadata, branding, portals, facilities, and migration status into UI DTOs.
 */
@Component
public class TenantOverviewMapper {

	public TenantSummaryResponse toSummaryDto(
		TenantRecord tenant,
		TenantBranding branding,
		long enabledPortalCount,
		long facilityCount,
		TenantMigrationHistory latestMigration
	) {
		return new TenantSummaryResponse(
			tenant.getId(),
			tenant.getTenantCode(),
			tenant.getOrganizationName(),
			tenant.getDomain(),
			tenant.getNpiNumber(),
			tenant.getStateCode(),
			tenant.getContactEmail(),
			tenant.getKeycloakRealm(),
			tenant.isActive(),
			branding != null,
			branding != null ? branding.getCompanyDisplayName() : tenant.getOrganizationName(),
			branding != null ? branding.getPrimaryColor() : null,
			branding != null ? branding.getCustomDomain() : null,
			enabledPortalCount,
			facilityCount,
			latestMigration != null ? latestMigration.getStatus() : null,
			latestMigration != null ? latestMigration.getExecutedAt() : null,
			tenant.getCreatedAt(),
			tenant.getUpdatedAt()
		);
	}

	public TenantOverviewResponse toOverviewDto(
		TenantRecord tenant,
		long facilityCount,
		long activeFacilityCount,
		TenantBrandingResponse branding,
		List<TenantPortalConfigResponse> portals,
		MigrationHistoryResponse latestMigration
	) {
		return new TenantOverviewResponse(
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
			facilityCount,
			activeFacilityCount,
			branding,
			portals,
			latestMigration,
			tenant.getCreatedAt(),
			tenant.getUpdatedAt()
		);
	}
}

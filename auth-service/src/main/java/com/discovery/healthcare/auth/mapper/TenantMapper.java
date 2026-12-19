package com.discovery.healthcare.auth.mapper;

import com.discovery.healthcare.auth.dto.response.TenantResponse;
import com.discovery.healthcare.auth.entity.Tenant;
import org.springframework.stereotype.Component;

/**
 * Maps {@link Tenant} entities to {@link TenantResponse} DTOs.
 */
@Component
public class TenantMapper {

	public TenantResponse toResponse(Tenant tenant) {
		return new TenantResponse(
			tenant.getId(),
			tenant.getTenantCode(),
			tenant.getOrganizationName(),
			tenant.getDomain(),
			tenant.getNpiNumber(),
			tenant.getStateCode(),
			tenant.getContactEmail(),
			tenant.getKeycloakOrgId(),
			tenant.isActive(),
			tenant.getCreatedAt(),
			tenant.getUpdatedAt()
		);
	}
}

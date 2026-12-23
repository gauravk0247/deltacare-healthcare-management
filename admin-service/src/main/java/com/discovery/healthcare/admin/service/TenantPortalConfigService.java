package com.discovery.healthcare.admin.service;

import com.discovery.healthcare.admin.dto.request.UpsertPortalConfigRequest;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.entity.PortalType;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

public interface TenantPortalConfigService {

	List<TenantPortalConfigResponse> getPortalsByTenantId(UUID tenantId, Authentication authentication);

	TenantPortalConfigResponse getPortalByTenantIdAndType(UUID tenantId, PortalType portalType, Authentication authentication);

	TenantPortalConfigResponse upsertPortal(
		UUID tenantId,
		PortalType portalType,
		UpsertPortalConfigRequest request,
		Authentication authentication
	);

	TenantPortalConfigResponse updatePortalStatus(
		UUID tenantId,
		PortalType portalType,
		boolean enabled,
		Authentication authentication
	);

	List<TenantPortalConfigResponse> initializeDefaultPortals(UUID tenantId, Authentication authentication);
}

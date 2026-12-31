package com.discovery.healthcare.auth.service;

import com.discovery.healthcare.auth.dto.request.CreateTenantRequest;
import com.discovery.healthcare.auth.dto.request.UpdateTenantRequest;
import com.discovery.healthcare.auth.dto.response.TenantResponse;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

/**
 * Service contract for onboarding and managing US healthcare provider tenants.
 */
public interface TenantService {

	TenantResponse createTenant(CreateTenantRequest request);

	default TenantResponse createTenant(CreateTenantRequest request, Authentication actor) {
		return createTenant(request);
	}

	List<TenantResponse> listTenants();

	TenantResponse getTenantByCode(String tenantCode);

	TenantResponse getTenantById(UUID id);

	TenantResponse updateTenant(UUID id, UpdateTenantRequest request);

	TenantResponse updateTenantStatus(UUID id, boolean active);
}

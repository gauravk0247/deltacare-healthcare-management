package com.discovery.healthcare.auth.service;

import com.discovery.healthcare.auth.dto.request.CreateTenantRequest;
import com.discovery.healthcare.auth.dto.response.TenantResponse;

import java.util.List;
import java.util.UUID;

/**
 * Service contract for onboarding and managing US healthcare provider tenants.
 */
public interface TenantService {

	TenantResponse createTenant(CreateTenantRequest request);

	List<TenantResponse> listTenants();

	TenantResponse getTenantByCode(String tenantCode);

	TenantResponse updateTenantStatus(UUID id, boolean active);
}

package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.config.KeycloakProperties;
import com.discovery.healthcare.auth.dto.request.CreateTenantRequest;
import com.discovery.healthcare.auth.dto.response.TenantResponse;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.exception.DuplicateResourceException;
import com.discovery.healthcare.auth.exception.ForbiddenOperationException;
import com.discovery.healthcare.auth.exception.ResourceNotFoundException;
import com.discovery.healthcare.auth.mapper.TenantMapper;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import com.discovery.healthcare.auth.service.TenantService;
import com.discovery.healthcare.auth.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service implementation for onboarding and managing US healthcare provider tenants
 * across PostgreSQL and Keycloak Organizations.
 */
@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {

	private final TenantRepository tenantRepository;
	private final KeycloakIdentityService keycloakIdentityService;
	private final KeycloakProperties keycloakProperties;
	private final TenantMapper tenantMapper;

	@Override
	@Transactional
	public TenantResponse createTenant(CreateTenantRequest request) {
		String tenantCode = TenantContext.normalize(request.tenantCode());
		if (TenantContext.PLATFORM_TENANT_ID.equals(tenantCode)) {
			throw new ForbiddenOperationException("Tenant code 'PLATFORM' is reserved");
		}
		String domain = request.domain().trim().toLowerCase();

		if (tenantRepository.existsByTenantCodeIgnoreCase(tenantCode)) {
			throw new DuplicateResourceException("Tenant code already exists: " + tenantCode);
		}
		if (tenantRepository.existsByDomainIgnoreCase(domain)) {
			throw new DuplicateResourceException("Tenant domain already exists: " + domain);
		}

		String keycloakOrgId = null;
		if (keycloakProperties.enabled()) {
			keycloakOrgId = keycloakIdentityService.createOrganization(
				tenantCode,
				request.organizationName().trim(),
				domain
			);
		}

		Tenant tenant = Tenant.builder()
			.tenantCode(tenantCode)
			.organizationName(request.organizationName().trim())
			.domain(domain)
			.npiNumber(request.npiNumber())
			.stateCode(request.stateCode())
			.contactEmail(request.contactEmail().trim().toLowerCase())
			.keycloakOrgId(keycloakOrgId)
			.active(true)
			.build();

		return tenantMapper.toResponse(tenantRepository.save(tenant));
	}

	@Override
	@Transactional(readOnly = true)
	public List<TenantResponse> listTenants() {
		return tenantRepository.findAllByOrderByCreatedAtDesc()
			.stream()
			.map(tenantMapper::toResponse)
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public TenantResponse getTenantByCode(String tenantCode) {
		Tenant tenant = tenantRepository.findByTenantCodeIgnoreCase(TenantContext.normalize(tenantCode))
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + tenantCode));
		return tenantMapper.toResponse(tenant);
	}

	@Override
	@Transactional
	public TenantResponse updateTenantStatus(UUID id, boolean active) {
		Tenant tenant = tenantRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + id));

		if (keycloakProperties.enabled()) {
			keycloakIdentityService.updateOrganizationEnabled(tenant.getKeycloakOrgId(), active);
		}
		tenant.setActive(active);
		return tenantMapper.toResponse(tenantRepository.save(tenant));
	}
}

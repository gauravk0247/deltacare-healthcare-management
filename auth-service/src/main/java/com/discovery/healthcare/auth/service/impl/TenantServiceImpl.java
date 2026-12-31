package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.client.AdminBootstrapClient;
import com.discovery.healthcare.auth.client.AdminMigrationClient;
import com.discovery.healthcare.auth.client.TenantBootstrapResult;
import com.discovery.healthcare.auth.client.TenantSchemaProvisionResult;
import com.discovery.healthcare.auth.config.KeycloakProperties;
import com.discovery.healthcare.auth.config.ServiceClientProperties;
import com.discovery.healthcare.auth.dto.request.CreateAdminAccountRequest;
import com.discovery.healthcare.auth.dto.request.CreateTenantRequest;
import com.discovery.healthcare.auth.dto.request.UpdateTenantRequest;
import com.discovery.healthcare.auth.dto.response.TenantResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.exception.DuplicateResourceException;
import com.discovery.healthcare.auth.exception.ForbiddenOperationException;
import com.discovery.healthcare.auth.exception.ResourceNotFoundException;
import com.discovery.healthcare.auth.mapper.TenantMapper;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.service.AdminManagementService;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import com.discovery.healthcare.auth.service.TenantService;
import com.discovery.healthcare.auth.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

/**
 * Service implementation for onboarding and managing US healthcare provider tenants
 * across PostgreSQL ({@code public.tenants} + per-tenant schema via {@code admin-service})
 * and Keycloak Organizations.
 */
@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {

	private final TenantRepository tenantRepository;
	private final KeycloakIdentityService keycloakIdentityService;
	private final KeycloakProperties keycloakProperties;
	private final ServiceClientProperties serviceClientProperties;
	private final AdminMigrationClient adminMigrationClient;
	private final AdminBootstrapClient adminBootstrapClient;
	private final AdminManagementService adminManagementService;
	private final TransactionTemplate transactionTemplate;
	private final TenantMapper tenantMapper;

	@Override
	public TenantResponse createTenant(CreateTenantRequest request) {
		return createTenant(request, SecurityContextHolder.getContext().getAuthentication());
	}

	@Override
	public TenantResponse createTenant(CreateTenantRequest request, Authentication actor) {
		String tenantCode = TenantContext.normalize(request.tenantCode());
		if (TenantContext.PLATFORM_TENANT_ID.equals(tenantCode)) {
			throw new ForbiddenOperationException("Tenant code 'PLATFORM' is reserved");
		}
		String domain = request.domain().trim().toLowerCase();

		// Commit the tenant record in public.tenants BEFORE calling admin-service over HTTP,
		// so admin-service sees the committed tenant UUID under READ COMMITTED isolation.
		Tenant saved = transactionTemplate.execute(status -> {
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
				.keycloakRealm(keycloakProperties.realm())
				.active(true)
				.build();

			return tenantRepository.saveAndFlush(tenant);
		});

		TenantSchemaProvisionResult schemaResult = null;
		TenantBootstrapResult bootstrapResult = null;
		if (saved != null && serviceClientProperties.autoProvisionTenantSchema()) {
			schemaResult = adminMigrationClient.provisionTenantSchema(saved.getId(), saved.getTenantCode());
			AdminBootstrapClient.BootstrapBrandingPayload brandingPayload =
				new AdminBootstrapClient.BootstrapBrandingPayload(
					request.themePreset(),
					request.primaryColor(),
					request.secondaryColor(),
					request.accentColor(),
					request.logoUrl(),
					request.tagline()
				);
			bootstrapResult = adminBootstrapClient.bootstrapTenant(
				saved.getId(),
				saved.getTenantCode(),
				brandingPayload.isEmpty() ? null : brandingPayload
			);
		}

		UserResponse initialAdmin = null;
		if (saved != null && request.initialAdmin() != null && actor != null) {
			CreateTenantRequest.InitialAdminRequest adminReq = request.initialAdmin();
			boolean hasPassword = adminReq.password() != null && !adminReq.password().isBlank();
			Boolean sendInvite = adminReq.sendInviteEmail() != null ? adminReq.sendInviteEmail() : !hasPassword;
			initialAdmin = adminManagementService.createAdmin(
				new CreateAdminAccountRequest(
					adminReq.username(),
					adminReq.email(),
					adminReq.password(),
					adminReq.fullName(),
					saved.getTenantCode(),
					sendInvite
				),
				actor
			);
		}

		return tenantMapper.toResponse(saved, schemaResult, bootstrapResult, initialAdmin);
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
	@Transactional(readOnly = true)
	public TenantResponse getTenantById(UUID id) {
		Tenant tenant = tenantRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + id));
		return tenantMapper.toResponse(tenant);
	}

	@Override
	@Transactional
	public TenantResponse updateTenant(UUID id, UpdateTenantRequest request) {
		Tenant tenant = tenantRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + id));

		String normalizedDomain = request.domain().trim().toLowerCase();
		if (!normalizedDomain.equalsIgnoreCase(tenant.getDomain())
			&& tenantRepository.existsByDomainIgnoreCaseAndIdNot(normalizedDomain, id)) {
			throw new DuplicateResourceException("Tenant domain already exists: " + normalizedDomain);
		}

		tenant.setOrganizationName(request.organizationName().trim());
		tenant.setDomain(normalizedDomain);
		tenant.setNpiNumber(request.npiNumber());
		tenant.setStateCode(request.stateCode());
		tenant.setContactEmail(request.contactEmail().trim().toLowerCase());

		return tenantMapper.toResponse(tenantRepository.save(tenant));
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

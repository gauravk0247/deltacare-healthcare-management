package com.discovery.healthcare.admin.service.impl;

import com.discovery.healthcare.admin.config.CacheConfig;
import com.discovery.healthcare.admin.dto.request.UpsertPortalConfigRequest;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.entity.PortalType;
import com.discovery.healthcare.admin.entity.TenantPortalConfig;
import com.discovery.healthcare.admin.entity.TenantRecord;
import com.discovery.healthcare.admin.exception.ResourceNotFoundException;
import com.discovery.healthcare.admin.mapper.TenantPortalConfigMapper;
import com.discovery.healthcare.admin.repository.TenantPortalConfigRepository;
import com.discovery.healthcare.admin.repository.TenantRecordRepository;
import com.discovery.healthcare.admin.service.TenantPortalConfigService;
import com.discovery.healthcare.admin.tenant.TenantAccessGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantPortalConfigServiceImpl implements TenantPortalConfigService {

	private final TenantPortalConfigRepository portalConfigRepository;
	private final TenantRecordRepository tenantRecordRepository;
	private final TenantPortalConfigMapper portalConfigMapper;
	private final TenantAccessGuard tenantAccessGuard;
	private final CacheManager cacheManager;

	@Override
	@Transactional(readOnly = true)
	@Cacheable(cacheNames = CacheConfig.CACHE_PORTALS_BY_TENANT_ID, key = "#tenantId")
	public List<TenantPortalConfigResponse> getPortalsByTenantId(UUID tenantId, Authentication authentication) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		return portalConfigRepository.findAllByTenantIdOrderByPortalTypeAsc(tenantId)
			.stream()
			.map(portalConfigMapper::toDto)
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public TenantPortalConfigResponse getPortalByTenantIdAndType(
		UUID tenantId,
		PortalType portalType,
		Authentication authentication
	) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantPortalConfig config = portalConfigRepository.findByTenantIdAndPortalType(tenantId, portalType)
			.orElseThrow(() -> new ResourceNotFoundException(
				"Portal configuration not found for tenant " + tenantId + " and portal " + portalType
			));
		return portalConfigMapper.toDto(config);
	}

	@Override
	@Transactional
	public TenantPortalConfigResponse upsertPortal(
		UUID tenantId,
		PortalType portalType,
		UpsertPortalConfigRequest request,
		Authentication authentication
	) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantPortalConfig config = portalConfigRepository.findByTenantIdAndPortalType(tenantId, portalType)
			.map(existing -> {
				portalConfigMapper.updateEntity(existing, request);
				return existing;
			})
			.orElseGet(() -> portalConfigMapper.toEntity(request, tenant, portalType));

		TenantPortalConfig saved = portalConfigRepository.save(config);
		evictPortalCaches(tenantId);
		return portalConfigMapper.toDto(saved);
	}

	@Override
	@Transactional
	public TenantPortalConfigResponse updatePortalStatus(
		UUID tenantId,
		PortalType portalType,
		boolean enabled,
		Authentication authentication
	) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantPortalConfig config = portalConfigRepository.findByTenantIdAndPortalType(tenantId, portalType)
			.orElseThrow(() -> new ResourceNotFoundException(
				"Portal configuration not found for tenant " + tenantId + " and portal " + portalType
			));

		config.setEnabled(enabled);
		TenantPortalConfig saved = portalConfigRepository.save(config);
		evictPortalCaches(tenantId);
		return portalConfigMapper.toDto(saved);
	}

	@Override
	@Transactional
	public List<TenantPortalConfigResponse> initializeDefaultPortals(UUID tenantId, Authentication authentication) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		List<TenantPortalConfig> existing = portalConfigRepository.findAllByTenantIdOrderByPortalTypeAsc(tenantId);
		List<TenantPortalConfig> toSave = new ArrayList<>();

		for (PortalType portalType : PortalType.values()) {
			boolean present = existing.stream().anyMatch(c -> c.getPortalType() == portalType);
			if (!present) {
				toSave.add(buildDefaultPortal(tenant, portalType));
			}
		}

		if (!toSave.isEmpty()) {
			portalConfigRepository.saveAll(toSave);
			evictPortalCaches(tenantId);
		}

		return portalConfigRepository.findAllByTenantIdOrderByPortalTypeAsc(tenantId)
			.stream()
			.map(portalConfigMapper::toDto)
			.toList();
	}

	private TenantPortalConfig buildDefaultPortal(TenantRecord tenant, PortalType portalType) {
		String prefix = switch (portalType) {
			case ADMIN -> "admin";
			case PROVIDER -> "provider";
			case PATIENT -> "patient";
		};
		String title = switch (portalType) {
			case ADMIN -> tenant.getOrganizationName() + " Admin Portal";
			case PROVIDER -> tenant.getOrganizationName() + " Provider Portal";
			case PATIENT -> tenant.getOrganizationName() + " Patient Portal";
		};
		String modules = switch (portalType) {
			case ADMIN -> "TENANT_SETTINGS,USER_MANAGEMENT,BRANDING,FACILITIES,REPORTS,AUDIT";
			case PROVIDER -> "EHR,APPOINTMENTS,TELEHEALTH,E_PRESCRIBING,LAB_ORDERS,MESSAGING";
			case PATIENT -> "APPOINTMENTS,MEDICAL_RECORDS,TELEHEALTH,BILLING,MESSAGING";
		};

		return TenantPortalConfig.builder()
			.tenantId(tenant.getId())
			.tenantCode(tenant.getTenantCode())
			.portalType(portalType)
			.enabled(true)
			.portalTitle(title)
			.subdomain(prefix + "." + tenant.getTenantCode())
			.portalUrl("https://" + prefix + "." + tenant.getDomain())
			.allowSelfRegistration(portalType == PortalType.PATIENT)
			.mfaRequired(portalType == PortalType.ADMIN)
			.ssoEnabled(false)
			.sessionTimeoutMinutes(portalType == PortalType.PATIENT ? 60 : 30)
			.enabledModules(modules)
			.build();
	}

	private TenantRecord findTenant(UUID tenantId) {
		return tenantRecordRepository.findById(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found for id: " + tenantId));
	}

	private void evictPortalCaches(UUID tenantId) {
		Cache portalCache = cacheManager.getCache(CacheConfig.CACHE_PORTALS_BY_TENANT_ID);
		if (portalCache != null) {
			portalCache.evict(tenantId);
		}
		Cache publicCache = cacheManager.getCache(CacheConfig.CACHE_BRANDING_BY_DOMAIN);
		if (publicCache != null) {
			publicCache.clear();
		}
		Cache dashboardCache = cacheManager.getCache(CacheConfig.CACHE_DASHBOARD_SUMMARY);
		if (dashboardCache != null) {
			dashboardCache.clear();
		}
	}
}

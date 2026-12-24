package com.discovery.healthcare.admin.service.impl;

import com.discovery.healthcare.admin.config.CacheConfig;
import com.discovery.healthcare.admin.dto.response.TenantBootstrapResponse;
import com.discovery.healthcare.admin.dto.response.TenantBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.entity.TenantBranding;
import com.discovery.healthcare.admin.entity.TenantRecord;
import com.discovery.healthcare.admin.exception.ResourceNotFoundException;
import com.discovery.healthcare.admin.mapper.TenantBrandingMapper;
import com.discovery.healthcare.admin.repository.TenantBrandingRepository;
import com.discovery.healthcare.admin.repository.TenantRecordRepository;
import com.discovery.healthcare.admin.service.TenantBootstrapService;
import com.discovery.healthcare.admin.service.TenantPortalConfigService;
import com.discovery.healthcare.admin.tenant.TenantAccessGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantBootstrapServiceImpl implements TenantBootstrapService {

	private static final String DEFAULT_PRIMARY_COLOR = "#0F4C81";
	private static final String DEFAULT_SECONDARY_COLOR = "#1E88E5";
	private static final String DEFAULT_ACCENT_COLOR = "#00A896";
	private static final String DEFAULT_TIMEZONE = "America/New_York";
	private static final String DEFAULT_LOCALE = "en-US";

	private final TenantRecordRepository tenantRecordRepository;
	private final TenantBrandingRepository brandingRepository;
	private final TenantBrandingMapper brandingMapper;
	private final TenantPortalConfigService portalConfigService;
	private final TenantAccessGuard tenantAccessGuard;
	private final CacheManager cacheManager;

	@Override
	@Transactional
	public TenantBootstrapResponse bootstrapTenant(UUID tenantId, Authentication authentication) {
		TenantRecord tenant = tenantRecordRepository.findById(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found for id: " + tenantId));
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		boolean brandingCreated = false;
		TenantBranding branding = brandingRepository.findByTenantId(tenantId).orElse(null);
		if (branding == null) {
			String domain = tenant.getDomain().trim().toLowerCase(Locale.ROOT);
			String orgName = tenant.getOrganizationName().trim();
			branding = brandingRepository.save(TenantBranding.builder()
				.tenantId(tenant.getId())
				.tenantCode(tenant.getTenantCode())
				.companyDisplayName(orgName)
				.legalName(orgName)
				.tagline("Powered by " + orgName)
				.primaryColor(DEFAULT_PRIMARY_COLOR)
				.secondaryColor(DEFAULT_SECONDARY_COLOR)
				.accentColor(DEFAULT_ACCENT_COLOR)
				.customDomain(domain)
				.adminPortalUrl("https://admin." + domain)
				.providerPortalUrl("https://provider." + domain)
				.patientPortalUrl("https://patient." + domain)
				.supportEmail(tenant.getContactEmail().trim().toLowerCase(Locale.ROOT))
				.websiteUrl("https://" + domain)
				.footerText("© " + orgName + ". All rights reserved.")
				.defaultTimezone(DEFAULT_TIMEZONE)
				.defaultLocale(DEFAULT_LOCALE)
				.active(true)
				.build());
			brandingCreated = true;
			evictCaches(branding, domain);
		}

		List<TenantPortalConfigResponse> portals = portalConfigService.initializeDefaultPortals(tenantId, authentication);
		TenantBrandingResponse brandingDto = brandingMapper.toDto(branding);

		return new TenantBootstrapResponse(
			tenant.getId(),
			tenant.getTenantCode(),
			brandingCreated,
			brandingDto,
			portals
		);
	}

	private void evictCaches(TenantBranding branding, String domain) {
		evict(CacheConfig.CACHE_BRANDING_BY_TENANT_ID, branding.getTenantId());
		evict(CacheConfig.CACHE_BRANDING_BY_TENANT_CODE, branding.getTenantCode().toLowerCase(Locale.ROOT));
		evict(CacheConfig.CACHE_BRANDING_BY_DOMAIN, domain.toLowerCase(Locale.ROOT));
		evict(CacheConfig.CACHE_BRANDING_BY_DOMAIN, "code:" + branding.getTenantCode().toLowerCase(Locale.ROOT));
		Cache dashboard = cacheManager.getCache(CacheConfig.CACHE_DASHBOARD_SUMMARY);
		if (dashboard != null) {
			dashboard.clear();
		}
	}

	private void evict(String cacheName, Object key) {
		Cache cache = cacheManager.getCache(cacheName);
		if (cache != null) {
			cache.evict(key);
		}
	}
}

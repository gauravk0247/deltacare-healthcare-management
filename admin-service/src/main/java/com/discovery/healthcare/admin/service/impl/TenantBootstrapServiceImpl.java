package com.discovery.healthcare.admin.service.impl;

import com.discovery.healthcare.admin.config.CacheConfig;
import com.discovery.healthcare.admin.dto.request.TenantBootstrapRequest;
import com.discovery.healthcare.admin.dto.response.TenantBootstrapResponse;
import com.discovery.healthcare.admin.dto.response.TenantBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.entity.TenantBranding;
import com.discovery.healthcare.admin.entity.TenantRecord;
import com.discovery.healthcare.admin.entity.ThemePreset;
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
	public TenantBootstrapResponse bootstrapTenant(
		UUID tenantId,
		TenantBootstrapRequest request,
		Authentication authentication
	) {
		TenantRecord tenant = tenantRecordRepository.findById(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found for id: " + tenantId));
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		String domain = tenant.getDomain().trim().toLowerCase(Locale.ROOT);
		boolean brandingCreated = false;
		TenantBranding branding = brandingRepository.findByTenantId(tenantId).orElse(null);

		if (branding == null) {
			String orgName = tenant.getOrganizationName().trim();
			ThemePreset preset = (request != null && request.themePreset() != null)
				? request.themePreset()
				: (request != null && request.primaryColor() != null && !request.primaryColor().isBlank()
					? null
					: ThemePreset.CLINICAL_BLUE);

			branding = TenantBranding.builder()
				.tenantId(tenant.getId())
				.tenantCode(tenant.getTenantCode())
				.companyDisplayName(orgName)
				.legalName(orgName)
				.tagline(request != null && hasText(request.tagline()) ? request.tagline().trim() : "Powered by " + orgName)
				.logoUrl(request != null ? trimOrNull(request.logoUrl()) : null)
				.darkLogoUrl(request != null ? trimOrNull(request.darkLogoUrl()) : null)
				.faviconUrl(request != null ? trimOrNull(request.faviconUrl()) : null)
				.primaryColor(request != null ? trimOrNull(request.primaryColor()) : null)
				.secondaryColor(request != null ? trimOrNull(request.secondaryColor()) : null)
				.accentColor(request != null ? trimOrNull(request.accentColor()) : null)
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
				.build();

			brandingMapper.applyGeneratedPalette(branding, preset);
			branding = brandingRepository.save(branding);
			brandingCreated = true;
			evictCaches(branding, domain);
		} else if (request != null && request.hasBrandingSelection()) {
			if (hasText(request.tagline())) {
				branding.setTagline(request.tagline().trim());
			}
			if (hasText(request.logoUrl())) {
				branding.setLogoUrl(request.logoUrl().trim());
			}
			if (hasText(request.darkLogoUrl())) {
				branding.setDarkLogoUrl(request.darkLogoUrl().trim());
			}
			if (hasText(request.faviconUrl())) {
				branding.setFaviconUrl(request.faviconUrl().trim());
			}
			ThemePreset preset = request.themePreset();
			boolean colorUpdated = preset != null
				|| hasText(request.primaryColor())
				|| hasText(request.secondaryColor())
				|| hasText(request.accentColor());
			if (colorUpdated) {
				if (hasText(request.primaryColor())) {
					branding.setPrimaryColor(request.primaryColor().trim());
				} else if (preset != null) {
					branding.setPrimaryColor(preset.getPrimaryColor());
				}
				if (hasText(request.secondaryColor())) {
					branding.setSecondaryColor(request.secondaryColor().trim());
				} else if (preset != null) {
					branding.setSecondaryColor(preset.getSecondaryColor());
				} else if (hasText(request.primaryColor())) {
					branding.setSecondaryColor(null);
				}
				if (hasText(request.accentColor())) {
					branding.setAccentColor(request.accentColor().trim());
				} else if (preset != null) {
					branding.setAccentColor(preset.getAccentColor());
				} else if (hasText(request.primaryColor())) {
					branding.setAccentColor(null);
				}
				brandingMapper.applyGeneratedPalette(branding, preset);
			}
			branding = brandingRepository.save(branding);
			evictCaches(branding, domain);
		} else if (branding.getColorPaletteJson() == null || branding.getColorPaletteJson().isBlank()) {
			brandingMapper.applyGeneratedPalette(branding, parsePreset(branding.getThemePreset()));
			branding = brandingRepository.save(branding);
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

	private ThemePreset parsePreset(String presetName) {
		if (!hasText(presetName)) {
			return null;
		}
		try {
			return ThemePreset.fromValue(presetName);
		} catch (IllegalArgumentException ex) {
			return null;
		}
	}

	private boolean hasText(String value) {
		return value != null && !value.isBlank();
	}

	private String trimOrNull(String value) {
		return hasText(value) ? value.trim() : null;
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

package com.discovery.healthcare.admin.service.impl;

import com.discovery.healthcare.admin.config.CacheConfig;
import com.discovery.healthcare.admin.dto.request.PatchTenantBrandingRequest;
import com.discovery.healthcare.admin.dto.request.UpsertTenantBrandingRequest;
import com.discovery.healthcare.admin.dto.response.ColorPaletteResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.dto.response.PublicBrandingResponse;
import com.discovery.healthcare.admin.dto.response.PublicPortalBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.dto.response.ThemePresetResponse;
import com.discovery.healthcare.admin.entity.PortalType;
import com.discovery.healthcare.admin.entity.TenantBranding;
import com.discovery.healthcare.admin.entity.TenantRecord;
import com.discovery.healthcare.admin.entity.ThemePreset;
import com.discovery.healthcare.admin.exception.DuplicateResourceException;
import com.discovery.healthcare.admin.exception.ResourceNotFoundException;
import com.discovery.healthcare.admin.mapper.TenantBrandingMapper;
import com.discovery.healthcare.admin.mapper.TenantPortalConfigMapper;
import com.discovery.healthcare.admin.repository.TenantBrandingRepository;
import com.discovery.healthcare.admin.repository.TenantPortalConfigRepository;
import com.discovery.healthcare.admin.repository.TenantRecordRepository;
import com.discovery.healthcare.admin.service.ColorPaletteGenerator;
import com.discovery.healthcare.admin.service.TenantBrandingService;
import com.discovery.healthcare.admin.tenant.TenantAccessGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantBrandingServiceImpl implements TenantBrandingService {

	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
		"createdAt", "updatedAt", "companyDisplayName", "tenantCode", "customDomain"
	);

	private final TenantBrandingRepository brandingRepository;
	private final TenantRecordRepository tenantRecordRepository;
	private final TenantPortalConfigRepository portalConfigRepository;
	private final TenantBrandingMapper brandingMapper;
	private final TenantPortalConfigMapper portalConfigMapper;
	private final ColorPaletteGenerator colorPaletteGenerator;
	private final TenantAccessGuard tenantAccessGuard;
	private final CacheManager cacheManager;

	@Override
	@Transactional
	public TenantBrandingResponse upsertByTenantId(
		UUID tenantId,
		UpsertTenantBrandingRequest request,
		Authentication authentication
	) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		String customDomain = normalizeDomain(request.customDomain());
		if (customDomain != null && brandingRepository.existsByCustomDomainIgnoreCaseAndTenantIdNot(customDomain, tenantId)) {
			throw new DuplicateResourceException("Custom domain is already assigned to another tenant: " + customDomain);
		}

		TenantBranding existing = brandingRepository.findByTenantId(tenantId).orElse(null);
		String previousDomain = existing != null ? existing.getCustomDomain() : null;

		TenantBranding saved;
		if (existing == null) {
			saved = brandingRepository.save(brandingMapper.toEntity(request, tenant));
		} else {
			brandingMapper.updateEntity(existing, request);
			saved = brandingRepository.save(existing);
		}

		evictBrandingCaches(saved, tenant.getDomain(), previousDomain);
		return brandingMapper.toDto(saved);
	}

	@Override
	@Transactional
	public TenantBrandingResponse patchByTenantId(
		UUID tenantId,
		PatchTenantBrandingRequest request,
		Authentication authentication
	) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantBranding entity = brandingRepository.findByTenantId(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Branding not configured for tenant id: " + tenantId));

		String previousDomain = entity.getCustomDomain();
		if (request.customDomain() != null) {
			String customDomain = normalizeDomain(request.customDomain());
			if (customDomain != null && brandingRepository.existsByCustomDomainIgnoreCaseAndTenantIdNot(customDomain, tenantId)) {
				throw new DuplicateResourceException("Custom domain is already assigned to another tenant: " + customDomain);
			}
		}

		brandingMapper.patchEntity(entity, request);
		TenantBranding saved = brandingRepository.save(entity);
		evictBrandingCaches(saved, tenant.getDomain(), previousDomain);
		return brandingMapper.toDto(saved);
	}

	@Override
	@Transactional(readOnly = true)
	@Cacheable(cacheNames = CacheConfig.CACHE_BRANDING_BY_TENANT_ID, key = "#tenantId")
	public TenantBrandingResponse getByTenantId(UUID tenantId, Authentication authentication) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantBranding branding = brandingRepository.findByTenantId(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Branding not configured for tenant id: " + tenantId));
		return brandingMapper.toDto(branding);
	}

	@Override
	@Transactional(readOnly = true)
	@Cacheable(cacheNames = CacheConfig.CACHE_BRANDING_BY_TENANT_CODE, key = "#tenantCode.trim().toLowerCase()")
	public TenantBrandingResponse getByTenantCode(String tenantCode, Authentication authentication) {
		TenantRecord tenant = tenantRecordRepository.findByTenantCodeIgnoreCase(tenantCode.trim())
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found for code: " + tenantCode));
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantBranding branding = brandingRepository.findByTenantId(tenant.getId())
			.orElseThrow(() -> new ResourceNotFoundException("Branding not configured for tenant code: " + tenantCode));
		return brandingMapper.toDto(branding);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<TenantBrandingResponse> listBrandings(
		Boolean active,
		String tenantCode,
		String search,
		int page,
		int size,
		String sortBy,
		String sortDir,
		Authentication authentication
	) {
		String scopedTenantCode = tenantAccessGuard.resolveFilterTenantCode(tenantCode, authentication);
		Pageable pageable = buildPageable(page, size, sortBy, sortDir);
		String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();

		Page<TenantBranding> resultPage = brandingRepository.searchBrandings(
			active, scopedTenantCode, normalizedSearch, pageable
		);
		return PageResponse.from(resultPage.map(brandingMapper::toDto));
	}

	@Override
	@Transactional
	public TenantBrandingResponse updateStatus(UUID tenantId, boolean enabled, Authentication authentication) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantBranding entity = brandingRepository.findByTenantId(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Branding not configured for tenant id: " + tenantId));

		entity.setActive(enabled);
		TenantBranding saved = brandingRepository.save(entity);
		evictBrandingCaches(saved, tenant.getDomain(), entity.getCustomDomain());
		return brandingMapper.toDto(saved);
	}

	@Override
	@Transactional
	public void deleteByTenantId(UUID tenantId, Authentication authentication) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantBranding entity = brandingRepository.findByTenantId(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Branding not configured for tenant id: " + tenantId));

		String previousDomain = entity.getCustomDomain();
		brandingRepository.delete(entity);
		evictBrandingCaches(entity, tenant.getDomain(), previousDomain);
	}

	@Override
	@Transactional(readOnly = true)
	@Cacheable(cacheNames = CacheConfig.CACHE_BRANDING_BY_DOMAIN, key = "#domain.trim().toLowerCase()")
	public PublicBrandingResponse resolvePublicByDomain(String domain) {
		String normalized = normalizeDomain(domain);
		if (normalized == null) {
			throw new IllegalArgumentException("Domain parameter must not be blank");
		}

		TenantBranding branding = brandingRepository.findByCustomDomainIgnoreCase(normalized).orElse(null);
		if (branding != null && branding.isActive()) {
			return brandingMapper.toPublicDto(branding, loadEnabledPortals(branding.getTenantId()));
		}

		TenantRecord tenant = tenantRecordRepository.findByDomainIgnoreCase(normalized)
			.orElseThrow(() -> new ResourceNotFoundException("No tenant branding found for domain: " + normalized));

		TenantBranding tenantBranding = brandingRepository.findByTenantId(tenant.getId())
			.filter(TenantBranding::isActive)
			.orElse(null);
		List<TenantPortalConfigResponse> portals = loadEnabledPortals(tenant.getId());

		return tenantBranding != null
			? brandingMapper.toPublicDto(tenantBranding, portals)
			: brandingMapper.toFallbackPublicDto(tenant, portals);
	}

	@Override
	@Transactional(readOnly = true)
	@Cacheable(cacheNames = CacheConfig.CACHE_BRANDING_BY_DOMAIN, key = "'code:' + #tenantCode.trim().toLowerCase()")
	public PublicBrandingResponse resolvePublicByTenantCode(String tenantCode) {
		if (tenantCode == null || tenantCode.isBlank()) {
			throw new IllegalArgumentException("Tenant code must not be blank");
		}
		TenantRecord tenant = tenantRecordRepository.findByTenantCodeIgnoreCase(tenantCode.trim())
			.orElseThrow(() -> new ResourceNotFoundException("No tenant found for code: " + tenantCode));

		TenantBranding tenantBranding = brandingRepository.findByTenantId(tenant.getId())
			.filter(TenantBranding::isActive)
			.orElse(null);
		List<TenantPortalConfigResponse> portals = loadEnabledPortals(tenant.getId());

		return tenantBranding != null
			? brandingMapper.toPublicDto(tenantBranding, portals)
			: brandingMapper.toFallbackPublicDto(tenant, portals);
	}

	@Override
	@Transactional(readOnly = true)
	public PublicPortalBrandingResponse resolvePublicPortal(PortalType portalType, String domain, String tenantCode) {
		PublicBrandingResponse base;
		if (tenantCode != null && !tenantCode.isBlank()) {
			base = resolvePublicByTenantCode(tenantCode);
		} else if (domain != null && !domain.isBlank()) {
			base = resolvePublicByDomain(domain);
		} else {
			throw new IllegalArgumentException("Either domain or tenantCode query parameter must be provided");
		}

		TenantRecord tenant = tenantRecordRepository.findByTenantCodeIgnoreCase(base.tenantCode())
			.orElseThrow(() -> new ResourceNotFoundException("No tenant found for code: " + base.tenantCode()));

		TenantPortalConfigResponse portal = portalConfigRepository
			.findByTenantIdAndPortalType(tenant.getId(), portalType)
			.map(portalConfigMapper::toDto)
			.orElse(null);

		boolean portalEnabled = portal == null || portal.enabled();
		String portalTitle = (portal != null && portal.portalTitle() != null && !portal.portalTitle().isBlank())
			? portal.portalTitle()
			: base.companyDisplayName() + " " + formatPortalLabel(portalType) + " Portal";
		String portalUrl = portal != null ? portal.portalUrl() : null;

		return new PublicPortalBrandingResponse(
			base.tenantCode(),
			portalType,
			portalEnabled,
			base.companyDisplayName(),
			portalTitle,
			base.tagline(),
			base.logoUrl(),
			base.darkLogoUrl(),
			base.faviconUrl(),
			base.primaryColor(),
			base.secondaryColor(),
			base.accentColor(),
			base.themePreset(),
			base.colorPalette(),
			base.customDomain(),
			portalUrl,
			base.supportEmail(),
			base.supportPhone(),
			base.websiteUrl(),
			base.footerText(),
			base.defaultTimezone(),
			base.defaultLocale(),
			portal
		);
	}

	@Override
	public List<ThemePresetResponse> listThemePresets() {
		return colorPaletteGenerator.listPresets();
	}

	@Override
	public ColorPaletteResponse previewColorPalette(
		ThemePreset themePreset,
		String primaryColor,
		String secondaryColor,
		String accentColor
	) {
		return colorPaletteGenerator.generate(themePreset, primaryColor, secondaryColor, accentColor);
	}

	@Override
	@Transactional(readOnly = true)
	public String getThemeCssByTenantCode(String tenantCode) {
		PublicBrandingResponse branding = resolvePublicByTenantCode(tenantCode);
		return colorPaletteGenerator.toCssStylesheet(branding.tenantCode(), branding.colorPalette());
	}

	private String formatPortalLabel(PortalType portalType) {
		return switch (portalType) {
			case ADMIN -> "Admin";
			case PROVIDER -> "Provider";
			case PATIENT -> "Patient";
		};
	}

	private List<TenantPortalConfigResponse> loadEnabledPortals(UUID tenantId) {
		return portalConfigRepository.findAllByTenantIdOrderByPortalTypeAsc(tenantId)
			.stream()
			.filter(p -> p.isEnabled())
			.map(portalConfigMapper::toDto)
			.toList();
	}

	private TenantRecord findTenant(UUID tenantId) {
		return tenantRecordRepository.findById(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found for id: " + tenantId));
	}

	private void evictBrandingCaches(TenantBranding branding, String tenantDomain, String previousCustomDomain) {
		evict(CacheConfig.CACHE_BRANDING_BY_TENANT_ID, branding.getTenantId());
		evict(CacheConfig.CACHE_BRANDING_BY_TENANT_CODE, branding.getTenantCode().toLowerCase(Locale.ROOT));
		evict(CacheConfig.CACHE_BRANDING_BY_DOMAIN, "code:" + branding.getTenantCode().toLowerCase(Locale.ROOT));
		if (branding.getCustomDomain() != null) {
			evict(CacheConfig.CACHE_BRANDING_BY_DOMAIN, branding.getCustomDomain().toLowerCase(Locale.ROOT));
		}
		if (previousCustomDomain != null) {
			evict(CacheConfig.CACHE_BRANDING_BY_DOMAIN, previousCustomDomain.toLowerCase(Locale.ROOT));
		}
		if (tenantDomain != null) {
			evict(CacheConfig.CACHE_BRANDING_BY_DOMAIN, tenantDomain.toLowerCase(Locale.ROOT));
		}
		clearCache(CacheConfig.CACHE_DASHBOARD_SUMMARY);
	}

	private void evict(String cacheName, Object key) {
		Cache cache = cacheManager.getCache(cacheName);
		if (cache != null) {
			cache.evict(key);
		}
	}

	private void clearCache(String cacheName) {
		Cache cache = cacheManager.getCache(cacheName);
		if (cache != null) {
			cache.clear();
		}
	}

	private String normalizeDomain(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim().toLowerCase(Locale.ROOT);
	}

	private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);
		String safeSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
		Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
		return PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortBy));
	}
}

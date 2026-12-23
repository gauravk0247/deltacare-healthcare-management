package com.discovery.healthcare.admin.mapper;

import com.discovery.healthcare.admin.dto.request.PatchTenantBrandingRequest;
import com.discovery.healthcare.admin.dto.request.UpsertTenantBrandingRequest;
import com.discovery.healthcare.admin.dto.response.PublicBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.entity.TenantBranding;
import com.discovery.healthcare.admin.entity.TenantRecord;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Standard mapper translating between {@link TenantBranding} entities and branding DTOs.
 */
@Component
public class TenantBrandingMapper {

	public TenantBranding toEntity(UpsertTenantBrandingRequest request, TenantRecord tenant) {
		return TenantBranding.builder()
			.tenantId(tenant.getId())
			.tenantCode(tenant.getTenantCode())
			.companyDisplayName(request.companyDisplayName().trim())
			.legalName(trimOrNull(request.legalName()))
			.tagline(trimOrNull(request.tagline()))
			.logoUrl(trimOrNull(request.logoUrl()))
			.darkLogoUrl(trimOrNull(request.darkLogoUrl()))
			.faviconUrl(trimOrNull(request.faviconUrl()))
			.primaryColor(trimOrNull(request.primaryColor()))
			.secondaryColor(trimOrNull(request.secondaryColor()))
			.accentColor(trimOrNull(request.accentColor()))
			.customDomain(normalizeDomain(request.customDomain()))
			.adminPortalUrl(trimOrNull(request.adminPortalUrl()))
			.providerPortalUrl(trimOrNull(request.providerPortalUrl()))
			.patientPortalUrl(trimOrNull(request.patientPortalUrl()))
			.supportEmail(normalizeEmail(request.supportEmail()))
			.supportPhone(trimOrNull(request.supportPhone()))
			.websiteUrl(trimOrNull(request.websiteUrl()))
			.footerText(trimOrNull(request.footerText()))
			.defaultTimezone(defaultIfBlank(request.defaultTimezone(), "UTC"))
			.defaultLocale(defaultIfBlank(request.defaultLocale(), "en-US"))
			.active(request.active() == null || request.active())
			.build();
	}

	public void updateEntity(TenantBranding entity, UpsertTenantBrandingRequest request) {
		entity.setCompanyDisplayName(request.companyDisplayName().trim());
		entity.setLegalName(trimOrNull(request.legalName()));
		entity.setTagline(trimOrNull(request.tagline()));
		entity.setLogoUrl(trimOrNull(request.logoUrl()));
		entity.setDarkLogoUrl(trimOrNull(request.darkLogoUrl()));
		entity.setFaviconUrl(trimOrNull(request.faviconUrl()));
		entity.setPrimaryColor(trimOrNull(request.primaryColor()));
		entity.setSecondaryColor(trimOrNull(request.secondaryColor()));
		entity.setAccentColor(trimOrNull(request.accentColor()));
		entity.setCustomDomain(normalizeDomain(request.customDomain()));
		entity.setAdminPortalUrl(trimOrNull(request.adminPortalUrl()));
		entity.setProviderPortalUrl(trimOrNull(request.providerPortalUrl()));
		entity.setPatientPortalUrl(trimOrNull(request.patientPortalUrl()));
		entity.setSupportEmail(normalizeEmail(request.supportEmail()));
		entity.setSupportPhone(trimOrNull(request.supportPhone()));
		entity.setWebsiteUrl(trimOrNull(request.websiteUrl()));
		entity.setFooterText(trimOrNull(request.footerText()));
		entity.setDefaultTimezone(defaultIfBlank(request.defaultTimezone(), "UTC"));
		entity.setDefaultLocale(defaultIfBlank(request.defaultLocale(), "en-US"));
		if (request.active() != null) {
			entity.setActive(request.active());
		}
	}

	public void patchEntity(TenantBranding entity, PatchTenantBrandingRequest request) {
		if (request.companyDisplayName() != null && !request.companyDisplayName().isBlank()) {
			entity.setCompanyDisplayName(request.companyDisplayName().trim());
		}
		if (request.legalName() != null) {
			entity.setLegalName(trimOrNull(request.legalName()));
		}
		if (request.tagline() != null) {
			entity.setTagline(trimOrNull(request.tagline()));
		}
		if (request.logoUrl() != null) {
			entity.setLogoUrl(trimOrNull(request.logoUrl()));
		}
		if (request.darkLogoUrl() != null) {
			entity.setDarkLogoUrl(trimOrNull(request.darkLogoUrl()));
		}
		if (request.faviconUrl() != null) {
			entity.setFaviconUrl(trimOrNull(request.faviconUrl()));
		}
		if (request.primaryColor() != null) {
			entity.setPrimaryColor(trimOrNull(request.primaryColor()));
		}
		if (request.secondaryColor() != null) {
			entity.setSecondaryColor(trimOrNull(request.secondaryColor()));
		}
		if (request.accentColor() != null) {
			entity.setAccentColor(trimOrNull(request.accentColor()));
		}
		if (request.customDomain() != null) {
			entity.setCustomDomain(normalizeDomain(request.customDomain()));
		}
		if (request.adminPortalUrl() != null) {
			entity.setAdminPortalUrl(trimOrNull(request.adminPortalUrl()));
		}
		if (request.providerPortalUrl() != null) {
			entity.setProviderPortalUrl(trimOrNull(request.providerPortalUrl()));
		}
		if (request.patientPortalUrl() != null) {
			entity.setPatientPortalUrl(trimOrNull(request.patientPortalUrl()));
		}
		if (request.supportEmail() != null) {
			entity.setSupportEmail(normalizeEmail(request.supportEmail()));
		}
		if (request.supportPhone() != null) {
			entity.setSupportPhone(trimOrNull(request.supportPhone()));
		}
		if (request.websiteUrl() != null) {
			entity.setWebsiteUrl(trimOrNull(request.websiteUrl()));
		}
		if (request.footerText() != null) {
			entity.setFooterText(trimOrNull(request.footerText()));
		}
		if (request.defaultTimezone() != null && !request.defaultTimezone().isBlank()) {
			entity.setDefaultTimezone(request.defaultTimezone().trim());
		}
		if (request.defaultLocale() != null && !request.defaultLocale().isBlank()) {
			entity.setDefaultLocale(request.defaultLocale().trim());
		}
		if (request.active() != null) {
			entity.setActive(request.active());
		}
	}

	public TenantBrandingResponse toDto(TenantBranding entity) {
		return new TenantBrandingResponse(
			entity.getId(),
			entity.getTenantId(),
			entity.getTenantCode(),
			entity.getCompanyDisplayName(),
			entity.getLegalName(),
			entity.getTagline(),
			entity.getLogoUrl(),
			entity.getDarkLogoUrl(),
			entity.getFaviconUrl(),
			entity.getPrimaryColor(),
			entity.getSecondaryColor(),
			entity.getAccentColor(),
			entity.getCustomDomain(),
			entity.getAdminPortalUrl(),
			entity.getProviderPortalUrl(),
			entity.getPatientPortalUrl(),
			entity.getSupportEmail(),
			entity.getSupportPhone(),
			entity.getWebsiteUrl(),
			entity.getFooterText(),
			entity.getDefaultTimezone(),
			entity.getDefaultLocale(),
			entity.isActive(),
			entity.getCreatedAt(),
			entity.getUpdatedAt()
		);
	}

	public PublicBrandingResponse toPublicDto(TenantBranding entity, List<TenantPortalConfigResponse> portals) {
		return new PublicBrandingResponse(
			entity.getTenantCode(),
			entity.getCompanyDisplayName(),
			entity.getTagline(),
			entity.getLogoUrl(),
			entity.getDarkLogoUrl(),
			entity.getFaviconUrl(),
			entity.getPrimaryColor(),
			entity.getSecondaryColor(),
			entity.getAccentColor(),
			entity.getCustomDomain(),
			entity.getSupportEmail(),
			entity.getSupportPhone(),
			entity.getWebsiteUrl(),
			entity.getFooterText(),
			entity.getDefaultTimezone(),
			entity.getDefaultLocale(),
			portals
		);
	}

	public PublicBrandingResponse toFallbackPublicDto(TenantRecord tenant, List<TenantPortalConfigResponse> portals) {
		return new PublicBrandingResponse(
			tenant.getTenantCode(),
			tenant.getOrganizationName(),
			null,
			null,
			null,
			null,
			null,
			null,
			null,
			tenant.getDomain(),
			tenant.getContactEmail(),
			null,
			null,
			null,
			"UTC",
			"en-US",
			portals
		);
	}

	private String trimOrNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	private String normalizeDomain(String value) {
		String trimmed = trimOrNull(value);
		return trimmed == null ? null : trimmed.toLowerCase(Locale.ROOT);
	}

	private String normalizeEmail(String value) {
		String trimmed = trimOrNull(value);
		return trimmed == null ? null : trimmed.toLowerCase(Locale.ROOT);
	}

	private String defaultIfBlank(String value, String fallback) {
		return (value == null || value.isBlank()) ? fallback : value.trim();
	}
}

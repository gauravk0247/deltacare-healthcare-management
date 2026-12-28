package com.discovery.healthcare.admin.mapper;

import com.discovery.healthcare.admin.dto.request.PatchTenantBrandingRequest;
import com.discovery.healthcare.admin.dto.request.UpsertTenantBrandingRequest;
import com.discovery.healthcare.admin.dto.response.ColorPaletteResponse;
import com.discovery.healthcare.admin.dto.response.PublicBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.entity.TenantBranding;
import com.discovery.healthcare.admin.entity.TenantRecord;
import com.discovery.healthcare.admin.entity.ThemePreset;
import com.discovery.healthcare.admin.service.ColorPaletteGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Standard mapper translating between {@link TenantBranding} entities and branding DTOs,
 * automatically generating and hydrating each tenant's white-label color panel.
 */
@Component
@RequiredArgsConstructor
public class TenantBrandingMapper {

	private final ColorPaletteGenerator colorPaletteGenerator;

	public TenantBranding toEntity(UpsertTenantBrandingRequest request, TenantRecord tenant) {
		TenantBranding entity = TenantBranding.builder()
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
			.themePreset(request.themePreset() != null ? request.themePreset().name() : null)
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
		applyGeneratedPalette(entity, request.themePreset());
		return entity;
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
		entity.setThemePreset(request.themePreset() != null ? request.themePreset().name() : null);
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
		applyGeneratedPalette(entity, request.themePreset());
	}

	public void patchEntity(TenantBranding entity, PatchTenantBrandingRequest request) {
		boolean colorChanged = false;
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
		if (request.themePreset() != null) {
			entity.setThemePreset(request.themePreset().name());
			// Reset explicit colors only when the caller switched preset without specifying custom colors.
			if (request.primaryColor() == null) {
				entity.setPrimaryColor(request.themePreset().getPrimaryColor());
			}
			if (request.secondaryColor() == null) {
				entity.setSecondaryColor(request.themePreset().getSecondaryColor());
			}
			if (request.accentColor() == null) {
				entity.setAccentColor(request.themePreset().getAccentColor());
			}
			colorChanged = true;
		}
		if (request.primaryColor() != null) {
			entity.setPrimaryColor(trimOrNull(request.primaryColor()));
			colorChanged = true;
		}
		if (request.secondaryColor() != null) {
			entity.setSecondaryColor(trimOrNull(request.secondaryColor()));
			colorChanged = true;
		}
		if (request.accentColor() != null) {
			entity.setAccentColor(trimOrNull(request.accentColor()));
			colorChanged = true;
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
		if (colorChanged || entity.getColorPaletteJson() == null || entity.getColorPaletteJson().isBlank()) {
			applyGeneratedPalette(entity, parsePresetSafely(entity.getThemePreset()));
		}
	}

	/**
	 * Generates and persists the full color panel JSON on {@code entity}, synchronizing the
	 * stored normalized base hex codes ({@code primaryColor}, {@code secondaryColor}, {@code accentColor}).
	 */
	public ColorPaletteResponse applyGeneratedPalette(TenantBranding entity, ThemePreset preset) {
		ColorPaletteResponse palette = colorPaletteGenerator.generate(
			preset,
			entity.getPrimaryColor(),
			entity.getSecondaryColor(),
			entity.getAccentColor()
		);
		entity.setPrimaryColor(palette.primary().base());
		entity.setSecondaryColor(palette.secondary().base());
		entity.setAccentColor(palette.accent().base());
		entity.setThemePreset(palette.themePreset());
		entity.setColorPaletteJson(colorPaletteGenerator.toJson(palette));
		return palette;
	}

	public TenantBrandingResponse toDto(TenantBranding entity) {
		ColorPaletteResponse palette = resolvePalette(entity);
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
			entity.getThemePreset(),
			palette,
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
		ColorPaletteResponse palette = resolvePalette(entity);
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
			entity.getThemePreset(),
			palette,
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
		ColorPaletteResponse defaultPalette = colorPaletteGenerator.generate(
			ThemePreset.CLINICAL_BLUE, null, null, null
		);
		return new PublicBrandingResponse(
			tenant.getTenantCode(),
			tenant.getOrganizationName(),
			null,
			null,
			null,
			null,
			defaultPalette.primary().base(),
			defaultPalette.secondary().base(),
			defaultPalette.accent().base(),
			defaultPalette.themePreset(),
			defaultPalette,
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

	private ColorPaletteResponse resolvePalette(TenantBranding entity) {
		ColorPaletteResponse persisted = colorPaletteGenerator.fromJson(entity.getColorPaletteJson());
		if (persisted != null) {
			return persisted;
		}
		return colorPaletteGenerator.generate(
			parsePresetSafely(entity.getThemePreset()),
			entity.getPrimaryColor(),
			entity.getSecondaryColor(),
			entity.getAccentColor()
		);
	}

	private ThemePreset parsePresetSafely(String presetName) {
		if (presetName == null || presetName.isBlank()) {
			return null;
		}
		try {
			return ThemePreset.fromValue(presetName);
		} catch (IllegalArgumentException ex) {
			return null;
		}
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

package com.discovery.healthcare.admin.service;

import com.discovery.healthcare.admin.dto.request.PatchTenantBrandingRequest;
import com.discovery.healthcare.admin.dto.request.UpsertTenantBrandingRequest;
import com.discovery.healthcare.admin.dto.response.ColorPaletteResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.dto.response.PublicBrandingResponse;
import com.discovery.healthcare.admin.dto.response.PublicPortalBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantBrandingResponse;
import com.discovery.healthcare.admin.dto.response.ThemePresetResponse;
import com.discovery.healthcare.admin.entity.PortalType;
import com.discovery.healthcare.admin.entity.ThemePreset;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

public interface TenantBrandingService {

	TenantBrandingResponse upsertByTenantId(UUID tenantId, UpsertTenantBrandingRequest request, Authentication authentication);

	TenantBrandingResponse patchByTenantId(UUID tenantId, PatchTenantBrandingRequest request, Authentication authentication);

	TenantBrandingResponse getByTenantId(UUID tenantId, Authentication authentication);

	TenantBrandingResponse getByTenantCode(String tenantCode, Authentication authentication);

	PageResponse<TenantBrandingResponse> listBrandings(
		Boolean active,
		String tenantCode,
		String search,
		int page,
		int size,
		String sortBy,
		String sortDir,
		Authentication authentication
	);

	TenantBrandingResponse updateStatus(UUID tenantId, boolean enabled, Authentication authentication);

	void deleteByTenantId(UUID tenantId, Authentication authentication);

	PublicBrandingResponse resolvePublicByDomain(String domain);

	PublicBrandingResponse resolvePublicByTenantCode(String tenantCode);

	PublicPortalBrandingResponse resolvePublicPortal(PortalType portalType, String domain, String tenantCode);

	List<ThemePresetResponse> listThemePresets();

	ColorPaletteResponse previewColorPalette(
		ThemePreset themePreset,
		String primaryColor,
		String secondaryColor,
		String accentColor
	);

	String getThemeCssByTenantCode(String tenantCode);
}

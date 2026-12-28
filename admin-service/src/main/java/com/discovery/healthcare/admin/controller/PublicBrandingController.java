package com.discovery.healthcare.admin.controller;

import com.discovery.healthcare.admin.dto.response.ApiResponse;
import com.discovery.healthcare.admin.dto.response.ColorPaletteResponse;
import com.discovery.healthcare.admin.dto.response.PublicBrandingResponse;
import com.discovery.healthcare.admin.dto.response.PublicPortalBrandingResponse;
import com.discovery.healthcare.admin.dto.response.ThemePresetResponse;
import com.discovery.healthcare.admin.entity.PortalType;
import com.discovery.healthcare.admin.entity.ThemePreset;
import com.discovery.healthcare.admin.service.TenantBrandingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Unauthenticated, cached endpoints used by white-label Admin, Provider, and Patient UIs
 * to resolve hospital branding, generated color panels, theme presets, and enabled portals prior to login.
 */
@RestController
@RequestMapping("/api/v1/public/branding")
@RequiredArgsConstructor
public class PublicBrandingController {

	private final TenantBrandingService brandingService;

	@GetMapping("/resolve")
	public ResponseEntity<ApiResponse<PublicBrandingResponse>> resolveByDomain(
		@RequestParam String domain
	) {
		PublicBrandingResponse response = brandingService.resolvePublicByDomain(domain);
		return ResponseEntity.ok(ApiResponse.ok("Branding resolved", response));
	}

	@GetMapping("/company/{tenantCode}")
	public ResponseEntity<ApiResponse<PublicBrandingResponse>> resolveByTenantCode(
		@PathVariable String tenantCode
	) {
		PublicBrandingResponse response = brandingService.resolvePublicByTenantCode(tenantCode);
		return ResponseEntity.ok(ApiResponse.ok("Branding resolved", response));
	}

	@GetMapping("/company/{tenantCode}/theme.css")
	public ResponseEntity<String> getThemeStylesheet(
		@PathVariable String tenantCode
	) {
		String css = brandingService.getThemeCssByTenantCode(tenantCode);
		return ResponseEntity.ok()
			.contentType(MediaType.valueOf("text/css;charset=UTF-8"))
			.body(css);
	}

	@GetMapping("/resolve-portal")
	public ResponseEntity<ApiResponse<PublicPortalBrandingResponse>> resolvePortal(
		@RequestParam PortalType portalType,
		@RequestParam(required = false) String domain,
		@RequestParam(required = false) String tenantCode
	) {
		PublicPortalBrandingResponse response = brandingService.resolvePublicPortal(portalType, domain, tenantCode);
		return ResponseEntity.ok(ApiResponse.ok("Portal branding resolved", response));
	}

	@GetMapping("/theme-presets")
	public ResponseEntity<ApiResponse<List<ThemePresetResponse>>> listThemePresets() {
		return ResponseEntity.ok(ApiResponse.ok("Theme presets fetched", brandingService.listThemePresets()));
	}

	@GetMapping("/color-panel/preview")
	public ResponseEntity<ApiResponse<ColorPaletteResponse>> previewColorPanel(
		@RequestParam(required = false) ThemePreset themePreset,
		@RequestParam(required = false) String primaryColor,
		@RequestParam(required = false) String secondaryColor,
		@RequestParam(required = false) String accentColor
	) {
		ColorPaletteResponse palette = brandingService.previewColorPalette(
			themePreset, primaryColor, secondaryColor, accentColor
		);
		return ResponseEntity.ok(ApiResponse.ok("Color panel preview generated", palette));
	}
}

package com.discovery.healthcare.admin.dto.response;

import java.util.Map;

/**
 * Complete white-label color panel generated from a tenant's selected brand colors.
 * Shared across {@code ADMIN}, {@code PROVIDER}, and {@code PATIENT} portals.
 */
public record ColorPaletteResponse(
	String themePreset,
	ColorScale primary,
	ColorScale secondary,
	ColorScale accent,
	SurfaceTokens surfaces,
	SemanticTokens semantic,
	Map<String, String> cssVariables
) {
	/**
	 * Interactive states and full 50–950 shade ramp derived from one base brand color.
	 */
	public record ColorScale(
		String base,
		String light,
		String dark,
		String hover,
		String active,
		String softBackground,
		String border,
		String contrastText,
		Map<String, String> shades
	) {
	}

	/**
	 * Cohesive background, navigation, border, and typography tokens tinted gently by the primary hue.
	 */
	public record SurfaceTokens(
		String pageBackground,
		String cardBackground,
		String sidebarBackground,
		String sidebarText,
		String headerBackground,
		String headerText,
		String borderColor,
		String textPrimary,
		String textSecondary,
		String textMuted
	) {
	}

	/**
	 * Accessible semantic status colors for clinical alerts, badges, and form validation.
	 */
	public record SemanticTokens(
		String success,
		String warning,
		String danger,
		String info
	) {
	}
}

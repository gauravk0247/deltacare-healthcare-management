package com.discovery.healthcare.admin.dto.response;

/**
 * Predefined healthcare theme preset paired with its full generated color panel.
 */
public record ThemePresetResponse(
	String preset,
	String label,
	String description,
	String primaryColor,
	String secondaryColor,
	String accentColor,
	ColorPaletteResponse palette
) {
}

package com.discovery.healthcare.admin.entity;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Arrays;

/**
 * Curated healthcare color presets used to generate a complete white-label color panel
 * when onboarding a tenant or customizing portal branding.
 */
public enum ThemePreset {
	CLINICAL_BLUE(
		"Clinical Blue",
		"Trusted classic blue palette ideal for hospitals and multi-specialty networks.",
		"#0F4C81",
		"#1E88E5",
		"#00A896"
	),
	EMERALD_HEALTH(
		"Emerald Health",
		"Fresh teal and emerald palette suited for modern clinics and preventive care.",
		"#0F766E",
		"#14B8A6",
		"#F59E0B"
	),
	ROYAL_INDIGO(
		"Royal Indigo",
		"Clean indigo palette suited for telehealth platforms and digital-first providers.",
		"#3730A3",
		"#6366F1",
		"#06B6D4"
	),
	BURGUNDY_CARE(
		"Burgundy Care",
		"Warm burgundy and rose palette suited for cardiac and specialty care centers.",
		"#881337",
		"#E11D48",
		"#0EA5E9"
	),
	SLATE_MODERN(
		"Slate Modern",
		"High-contrast minimal slate palette with crisp sky blue accents.",
		"#1E293B",
		"#475569",
		"#0EA5E9"
	),
	FOREST_WELLNESS(
		"Forest Wellness",
		"Calm green palette ideal for wellness, behavioral health, and family medicine.",
		"#166534",
		"#22C55E",
		"#0284C7"
	);

	private final String label;
	private final String description;
	private final String primaryColor;
	private final String secondaryColor;
	private final String accentColor;

	ThemePreset(String label, String description, String primaryColor, String secondaryColor, String accentColor) {
		this.label = label;
		this.description = description;
		this.primaryColor = primaryColor;
		this.secondaryColor = secondaryColor;
		this.accentColor = accentColor;
	}

	public String getLabel() {
		return label;
	}

	public String getDescription() {
		return description;
	}

	public String getPrimaryColor() {
		return primaryColor;
	}

	public String getSecondaryColor() {
		return secondaryColor;
	}

	public String getAccentColor() {
		return accentColor;
	}

	@JsonCreator
	public static ThemePreset fromValue(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String normalized = raw.trim().toUpperCase().replace('-', '_').replace(' ', '_');
		return Arrays.stream(values())
			.filter(preset -> preset.name().equals(normalized))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException(
				"Unsupported theme preset: " + raw + ". Allowed values: " + Arrays.toString(values())
			));
	}
}

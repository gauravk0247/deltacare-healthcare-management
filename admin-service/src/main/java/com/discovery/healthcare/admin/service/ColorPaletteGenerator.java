package com.discovery.healthcare.admin.service;

import com.discovery.healthcare.admin.dto.response.ColorPaletteResponse;
import com.discovery.healthcare.admin.dto.response.ColorPaletteResponse.ColorScale;
import com.discovery.healthcare.admin.dto.response.ColorPaletteResponse.SemanticTokens;
import com.discovery.healthcare.admin.dto.response.ColorPaletteResponse.SurfaceTokens;
import com.discovery.healthcare.admin.dto.response.ThemePresetResponse;
import com.discovery.healthcare.admin.entity.ThemePreset;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Generates a full, WCAG-aware white-label color panel (50–950 shades, interactive states,
 * contrast-safe foreground text, surface tokens, semantic colors, and CSS variables) from
 * a hospital tenant's selected brand colors.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ColorPaletteGenerator {

	private static final Pattern HEX_PATTERN = Pattern.compile("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$");
	private static final String WHITE = "#FFFFFF";
	private static final String SLATE_900 = "#0F172A";

	// Target HSL lightness stops for shades 50..950 (500 keeps the exact user-selected base color).
	private static final int[] SHADE_KEYS = {50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 950};
	private static final double[] SHADE_LIGHTNESS = {
		0.96, 0.91, 0.82, 0.70, 0.58, -1.0, 0.42, 0.34, 0.26, 0.19, 0.12
	};

	private final ObjectMapper objectMapper;

	/**
	 * Resolves effective primary, secondary, and accent hex codes and derives a complete color panel.
	 * If only {@code primaryColor} is provided, harmonious secondary and accent colors are computed automatically.
	 */
	public ColorPaletteResponse generate(
		ThemePreset preset,
		String primaryColor,
		String secondaryColor,
		String accentColor
	) {
		ThemePreset effectivePreset = preset != null ? preset : ThemePreset.CLINICAL_BLUE;
		String basePrimary = normalizeHex(primaryColor);
		if (basePrimary == null) {
			basePrimary = effectivePreset.getPrimaryColor();
		}

		String baseSecondary = normalizeHex(secondaryColor);
		if (baseSecondary == null) {
			baseSecondary = (primaryColor != null && !primaryColor.isBlank() && preset == null)
				? deriveShiftedColor(basePrimary, 28.0, 0.0, 0.04)
				: effectivePreset.getSecondaryColor();
		}

		String baseAccent = normalizeHex(accentColor);
		if (baseAccent == null) {
			baseAccent = (primaryColor != null && !primaryColor.isBlank() && preset == null)
				? deriveShiftedColor(basePrimary, 145.0, 0.08, -0.02)
				: effectivePreset.getAccentColor();
		}

		ColorScale primaryScale = buildScale(basePrimary);
		ColorScale secondaryScale = buildScale(baseSecondary);
		ColorScale accentScale = buildScale(baseAccent);
		SurfaceTokens surfaces = buildSurfaces(basePrimary);
		SemanticTokens semantic = new SemanticTokens("#15803D", "#D97706", "#DC2626", "#0284C7");

		Map<String, String> cssVariables = buildCssVariables(primaryScale, secondaryScale, accentScale, surfaces, semantic);
		String presetName = preset != null ? preset.name() : null;

		return new ColorPaletteResponse(
			presetName,
			primaryScale,
			secondaryScale,
			accentScale,
			surfaces,
			semantic,
			cssVariables
		);
	}

	/**
	 * Returns all predefined healthcare theme presets with their generated color panels.
	 */
	public List<ThemePresetResponse> listPresets() {
		return Arrays.stream(ThemePreset.values())
			.map(preset -> new ThemePresetResponse(
				preset.name(),
				preset.getLabel(),
				preset.getDescription(),
				preset.getPrimaryColor(),
				preset.getSecondaryColor(),
				preset.getAccentColor(),
				generate(preset, preset.getPrimaryColor(), preset.getSecondaryColor(), preset.getAccentColor())
			))
			.toList();
	}

	/**
	 * Normalizes a 3- or 6-digit hex code to uppercase {@code #RRGGBB}. Returns {@code null} when blank.
	 */
	public String normalizeHex(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String trimmed = raw.trim();
		if (!HEX_PATTERN.matcher(trimmed).matches()) {
			throw new IllegalArgumentException("Invalid hex color code: " + raw + ". Expected format #RGB or #RRGGBB.");
		}
		String hex = trimmed.substring(1).toUpperCase(Locale.ROOT);
		if (hex.length() == 3) {
			return "#"
				+ hex.charAt(0) + hex.charAt(0)
				+ hex.charAt(1) + hex.charAt(1)
				+ hex.charAt(2) + hex.charAt(2);
		}
		return "#" + hex;
	}

	/**
	 * Renders a complete {@code :root { ... }} CSS stylesheet block from a generated color panel.
	 */
	public String toCssStylesheet(String tenantCode, ColorPaletteResponse palette) {
		StringBuilder css = new StringBuilder();
		css.append("/* Auto-generated white-label color panel for tenant: ")
			.append(tenantCode)
			.append(" */\n:root {\n");
		palette.cssVariables().forEach((key, value) ->
			css.append("  ").append(key).append(": ").append(value).append(";\n")
		);
		css.append("}\n");
		return css.toString();
	}

	public String toJson(ColorPaletteResponse palette) {
		try {
			return objectMapper.writeValueAsString(palette);
		} catch (RuntimeException ex) {
			log.warn("Failed to serialize color palette to JSON: {}", ex.getMessage());
			return null;
		}
	}

	public ColorPaletteResponse fromJson(String json) {
		if (json == null || json.isBlank()) {
			return null;
		}
		try {
			return objectMapper.readValue(json, ColorPaletteResponse.class);
		} catch (RuntimeException ex) {
			log.warn("Failed to deserialize persisted color palette JSON, regenerating: {}", ex.getMessage());
			return null;
		}
	}

	private ColorScale buildScale(String baseHex) {
		double[] hsl = hexToHsl(baseHex);
		Map<String, String> shades = new LinkedHashMap<>();

		for (int i = 0; i < SHADE_KEYS.length; i++) {
			int key = SHADE_KEYS[i];
			if (key == 500) {
				shades.put("500", baseHex);
			} else {
				double targetL = SHADE_LIGHTNESS[i];
				double adjustedS = adjustSaturationForLightness(hsl[1], targetL);
				shades.put(String.valueOf(key), hslToHex(hsl[0], adjustedS, targetL));
			}
		}

		String light = hslToHex(hsl[0], adjustSaturationForLightness(hsl[1], Math.min(0.92, hsl[2] + 0.16)), Math.min(0.92, hsl[2] + 0.16));
		String dark = hslToHex(hsl[0], adjustSaturationForLightness(hsl[1], Math.max(0.10, hsl[2] - 0.14)), Math.max(0.10, hsl[2] - 0.14));
		String hover = hslToHex(hsl[0], adjustSaturationForLightness(hsl[1], Math.max(0.08, hsl[2] - 0.08)), Math.max(0.08, hsl[2] - 0.08));
		String active = hslToHex(hsl[0], adjustSaturationForLightness(hsl[1], Math.max(0.06, hsl[2] - 0.14)), Math.max(0.06, hsl[2] - 0.14));
		String softBackground = shades.get("50");
		String border = shades.get("200");
		String contrastText = chooseReadableText(baseHex);

		return new ColorScale(
			baseHex,
			light,
			dark,
			hover,
			active,
			softBackground,
			border,
			contrastText,
			shades
		);
	}

	private SurfaceTokens buildSurfaces(String primaryHex) {
		double[] hsl = hexToHsl(primaryHex);
		double hue = hsl[0];
		double subtleSat = Math.min(0.18, hsl[1] * 0.25);

		String pageBackground = hslToHex(hue, subtleSat, 0.98);
		String cardBackground = WHITE;
		String sidebarBackground = hslToHex(hue, Math.min(0.32, Math.max(0.12, hsl[1] * 0.45)), 0.14);
		String sidebarText = chooseReadableText(sidebarBackground);
		String headerBackground = WHITE;
		String headerText = SLATE_900;
		String borderColor = hslToHex(hue, Math.min(0.16, hsl[1] * 0.22), 0.89);

		return new SurfaceTokens(
			pageBackground,
			cardBackground,
			sidebarBackground,
			sidebarText,
			headerBackground,
			headerText,
			borderColor,
			SLATE_900,
			"#475569",
			"#64748B"
		);
	}

	private Map<String, String> buildCssVariables(
		ColorScale primary,
		ColorScale secondary,
		ColorScale accent,
		SurfaceTokens surfaces,
		SemanticTokens semantic
	) {
		Map<String, String> vars = new LinkedHashMap<>();
		addScaleVars(vars, "primary", primary);
		addScaleVars(vars, "secondary", secondary);
		addScaleVars(vars, "accent", accent);

		vars.put("--surface-page", surfaces.pageBackground());
		vars.put("--surface-card", surfaces.cardBackground());
		vars.put("--surface-sidebar", surfaces.sidebarBackground());
		vars.put("--surface-sidebar-text", surfaces.sidebarText());
		vars.put("--surface-header", surfaces.headerBackground());
		vars.put("--surface-header-text", surfaces.headerText());
		vars.put("--surface-border", surfaces.borderColor());
		vars.put("--text-primary", surfaces.textPrimary());
		vars.put("--text-secondary", surfaces.textSecondary());
		vars.put("--text-muted", surfaces.textMuted());

		vars.put("--color-success", semantic.success());
		vars.put("--color-warning", semantic.warning());
		vars.put("--color-danger", semantic.danger());
		vars.put("--color-info", semantic.info());
		return vars;
	}

	private void addScaleVars(Map<String, String> vars, String name, ColorScale scale) {
		String prefix = "--brand-" + name;
		vars.put(prefix, scale.base());
		vars.put(prefix + "-light", scale.light());
		vars.put(prefix + "-dark", scale.dark());
		vars.put(prefix + "-hover", scale.hover());
		vars.put(prefix + "-active", scale.active());
		vars.put(prefix + "-soft", scale.softBackground());
		vars.put(prefix + "-border", scale.border());
		vars.put(prefix + "-contrast-text", scale.contrastText());
		scale.shades().forEach((step, hex) -> vars.put(prefix + "-" + step, hex));
	}

	private String deriveShiftedColor(String hex, double hueShift, double satDelta, double lightDelta) {
		double[] hsl = hexToHsl(hex);
		double h = (hsl[0] + hueShift) % 360.0;
		if (h < 0) {
			h += 360.0;
		}
		double s = clamp(hsl[1] + satDelta, 0.25, 0.90);
		double l = clamp(hsl[2] + lightDelta, 0.28, 0.62);
		return hslToHex(h, s, l);
	}

	private double adjustSaturationForLightness(double saturation, double targetLightness) {
		if (targetLightness >= 0.90) {
			return Math.min(saturation, 0.55);
		}
		if (targetLightness <= 0.18) {
			return Math.min(saturation * 0.92, 0.72);
		}
		return saturation;
	}

	/**
	 * Picks white or dark slate text using WCAG 2.1 relative luminance contrast ratios.
	 */
	private String chooseReadableText(String backgroundHex) {
		double bgLum = relativeLuminance(backgroundHex);
		double whiteLum = 1.0;
		double darkLum = relativeLuminance(SLATE_900);

		double contrastWhite = (Math.max(whiteLum, bgLum) + 0.05) / (Math.min(whiteLum, bgLum) + 0.05);
		double contrastDark = (Math.max(darkLum, bgLum) + 0.05) / (Math.min(darkLum, bgLum) + 0.05);
		return contrastWhite >= contrastDark ? WHITE : SLATE_900;
	}

	private double relativeLuminance(String hex) {
		int[] rgb = hexToRgb(hex);
		double r = linearizeChannel(rgb[0] / 255.0);
		double g = linearizeChannel(rgb[1] / 255.0);
		double b = linearizeChannel(rgb[2] / 255.0);
		return 0.2126 * r + 0.7152 * g + 0.0722 * b;
	}

	private double linearizeChannel(double c) {
		return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
	}

	private int[] hexToRgb(String hex) {
		String clean = hex.startsWith("#") ? hex.substring(1) : hex;
		int r = Integer.parseInt(clean.substring(0, 2), 16);
		int g = Integer.parseInt(clean.substring(2, 4), 16);
		int b = Integer.parseInt(clean.substring(4, 6), 16);
		return new int[]{r, g, b};
	}

	private double[] hexToHsl(String hex) {
		int[] rgb = hexToRgb(hex);
		double r = rgb[0] / 255.0;
		double g = rgb[1] / 255.0;
		double b = rgb[2] / 255.0;

		double max = Math.max(r, Math.max(g, b));
		double min = Math.min(r, Math.min(g, b));
		double h = 0.0;
		double s = 0.0;
		double l = (max + min) / 2.0;

		if (max != min) {
			double d = max - min;
			s = l > 0.5 ? d / (2.0 - max - min) : d / (max + min);
			if (max == r) {
				h = (g - b) / d + (g < b ? 6.0 : 0.0);
			} else if (max == g) {
				h = (b - r) / d + 2.0;
			} else {
				h = (r - g) / d + 4.0;
			}
			h *= 60.0;
		}
		return new double[]{h, s, l};
	}

	private String hslToHex(double h, double s, double l) {
		double c = (1.0 - Math.abs(2.0 * l - 1.0)) * s;
		double x = c * (1.0 - Math.abs(((h / 60.0) % 2.0) - 1.0));
		double m = l - c / 2.0;

		double rPrime;
		double gPrime;
		double bPrime;
		if (h < 60) {
			rPrime = c; gPrime = x; bPrime = 0;
		} else if (h < 120) {
			rPrime = x; gPrime = c; bPrime = 0;
		} else if (h < 180) {
			rPrime = 0; gPrime = c; bPrime = x;
		} else if (h < 240) {
			rPrime = 0; gPrime = x; bPrime = c;
		} else if (h < 300) {
			rPrime = x; gPrime = 0; bPrime = c;
		} else {
			rPrime = c; gPrime = 0; bPrime = x;
		}

		int r = (int) Math.round(clamp((rPrime + m) * 255.0, 0, 255));
		int g = (int) Math.round(clamp((gPrime + m) * 255.0, 0, 255));
		int b = (int) Math.round(clamp((bPrime + m) * 255.0, 0, 255));
		return String.format("#%02X%02X%02X", r, g, b);
	}

	private double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}
}

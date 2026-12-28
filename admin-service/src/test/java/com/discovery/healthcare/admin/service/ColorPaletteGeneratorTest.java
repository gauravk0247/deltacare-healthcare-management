package com.discovery.healthcare.admin.service;

import com.discovery.healthcare.admin.dto.response.ColorPaletteResponse;
import com.discovery.healthcare.admin.dto.response.ThemePresetResponse;
import com.discovery.healthcare.admin.entity.ThemePreset;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColorPaletteGeneratorTest {

	private final ColorPaletteGenerator generator = new ColorPaletteGenerator(new ObjectMapper());

	@Test
	void generate_fromCustomPrimaryOnly_derivesCompleteColorPanelAndCssVariables() {
		ColorPaletteResponse palette = generator.generate(null, "#0f766e", null, null);

		assertEquals("#0F766E", palette.primary().base());
		assertEquals("#0F766E", palette.primary().shades().get("500"));
		assertEquals(11, palette.primary().shades().size());
		assertEquals("#FFFFFF", palette.primary().contrastText());
		assertNotNull(palette.secondary().base());
		assertNotNull(palette.accent().base());
		assertEquals(palette.primary().base(), palette.cssVariables().get("--brand-primary"));
		assertEquals(palette.surfaces().pageBackground(), palette.cssVariables().get("--surface-page"));
		assertEquals(palette.semantic().danger(), palette.cssVariables().get("--color-danger"));
	}

	@Test
	void generate_shorthandHexLightColor_picksDarkContrastText() {
		ColorPaletteResponse palette = generator.generate(null, "#ff0", null, null);

		assertEquals("#FFFF00", palette.primary().base());
		assertEquals("#0F172A", palette.primary().contrastText());
	}

	@Test
	void generate_fromPreset_appliesPresetColorsAndName() {
		ColorPaletteResponse palette = generator.generate(ThemePreset.EMERALD_HEALTH, null, null, null);

		assertEquals("EMERALD_HEALTH", palette.themePreset());
		assertEquals("#0F766E", palette.primary().base());
		assertEquals("#14B8A6", palette.secondary().base());
		assertEquals("#F59E0B", palette.accent().base());
	}

	@Test
	void listPresets_returnsAllCuratedHealthcarePresets() {
		List<ThemePresetResponse> presets = generator.listPresets();

		assertEquals(ThemePreset.values().length, presets.size());
		assertTrue(presets.stream().allMatch(p -> p.palette() != null && !p.palette().cssVariables().isEmpty()));
	}

	@Test
	void jsonRoundTrip_andCssStylesheetRendering_work() {
		ColorPaletteResponse palette = generator.generate(ThemePreset.ROYAL_INDIGO, null, null, null);
		String json = generator.toJson(palette);
		assertNotNull(json);

		ColorPaletteResponse restored = generator.fromJson(json);
		assertEquals(palette.primary().base(), restored.primary().base());
		assertEquals(palette.cssVariables(), restored.cssVariables());

		String css = generator.toCssStylesheet("moyo", palette);
		assertTrue(css.contains(":root {"));
		assertTrue(css.contains("--brand-primary: #3730A3;"));
		assertFalse(css.isBlank());
	}

	@Test
	void normalizeHex_rejectsInvalidValue() {
		assertThrows(IllegalArgumentException.class, () -> generator.normalizeHex("green"));
	}
}

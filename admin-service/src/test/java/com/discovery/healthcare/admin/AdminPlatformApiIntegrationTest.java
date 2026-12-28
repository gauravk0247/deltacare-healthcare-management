package com.discovery.healthcare.admin;

import com.discovery.healthcare.admin.repository.TenantBrandingRepository;
import com.discovery.healthcare.admin.repository.TenantFacilityRepository;
import com.discovery.healthcare.admin.repository.TenantMigrationHistoryRepository;
import com.discovery.healthcare.admin.repository.TenantPortalConfigRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestJwtDecoderConfig.class)
class AdminPlatformApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private CacheManager cacheManager;

	@Autowired
	private TenantBrandingRepository brandingRepository;

	@Autowired
	private TenantPortalConfigRepository portalConfigRepository;

	@Autowired
	private TenantFacilityRepository facilityRepository;

	@Autowired
	private TenantMigrationHistoryRepository migrationHistoryRepository;

	private UUID mayoId;
	private UUID mercyId;

	@BeforeEach
	void setUp() {
		cacheManager.getCacheNames().forEach(name -> {
			var cache = cacheManager.getCache(name);
			if (cache != null) {
				cache.clear();
			}
		});
		facilityRepository.deleteAll();
		portalConfigRepository.deleteAll();
		brandingRepository.deleteAll();
		migrationHistoryRepository.deleteAll();
		jdbcTemplate.update("DELETE FROM tenants");

		mayoId = UUID.randomUUID();
		mercyId = UUID.randomUUID();
		Timestamp now = Timestamp.from(Instant.now());

		jdbcTemplate.update(
			"""
			INSERT INTO tenants (id, tenant_code, organization_name, domain, npi_number, state_code, contact_email, keycloak_realm, active, created_at, updated_at)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
			""",
			mayoId, "mayo-clinic", "Mayo Clinic", "mayo.deltacare.test", "1234567890", "MN", "admin@mayo.test", "deltacare", true, now, now
		);
		jdbcTemplate.update(
			"""
			INSERT INTO tenants (id, tenant_code, organization_name, domain, npi_number, state_code, contact_email, keycloak_realm, active, created_at, updated_at)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
			""",
			mercyId, "mercy-health", "Mercy Health", "mercy.deltacare.test", "0987654321", "TX", "admin@mercy.test", "deltacare", true, now, now
		);
	}

	private RequestPostProcessor superAdminJwt() {
		return jwt()
			.jwt(j -> j
				.claim("preferred_username", "superadmin")
				.claim("tenant_id", "PLATFORM")
				.claim("realm_access", Map.of("roles", List.of("SUPER_ADMIN")))
			)
			.authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
	}

	private RequestPostProcessor tenantAdminJwt(String tenantCode) {
		return jwt()
			.jwt(j -> j
				.claim("preferred_username", "admin-" + tenantCode)
				.claim("tenant_id", tenantCode)
				.claim("realm_access", Map.of("roles", List.of("ADMIN")))
			)
			.authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
	}

	@Test
	void brandingAndPublicResolutionLifecycleWorksWithValidationAndTenantIsolation() throws Exception {
		// Unauthenticated fallback resolves tenant info before branding exists
		mockMvc.perform(get("/api/v1/public/branding/resolve").param("domain", "mayo.deltacare.test"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.tenantCode").value("mayo-clinic"))
			.andExpect(jsonPath("$.data.companyDisplayName").value("Mayo Clinic"));

		// Invalid hex color fails validation
		mockMvc.perform(put("/api/v1/admin/branding/company/{tenantId}", mayoId)
				.with(superAdminJwt())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"companyDisplayName": "Mayo Care",
						"primaryColor": "not-a-hex"
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.data.primaryColor").exists());

		// SuperAdmin configures white-label branding for Mayo Clinic
		mockMvc.perform(put("/api/v1/admin/branding/company/{tenantId}", mayoId)
				.with(superAdminJwt())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"companyDisplayName": "Mayo Care WhiteLabel",
						"legalName": "Mayo Clinic Health System LLC",
						"tagline": "Connected Care Everywhere",
						"logoUrl": "https://cdn.mayo.test/logo.svg",
						"primaryColor": "#0A66C2",
						"secondaryColor": "#1E293B",
						"customDomain": "portal.mayocare.test",
						"adminPortalUrl": "https://admin.mayocare.test",
						"providerPortalUrl": "https://provider.mayocare.test",
						"patientPortalUrl": "https://patient.mayocare.test",
						"supportEmail": "support@mayocare.test",
						"defaultTimezone": "America/Chicago",
						"defaultLocale": "en-US"
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.companyDisplayName").value("Mayo Care WhiteLabel"))
			.andExpect(jsonPath("$.data.customDomain").value("portal.mayocare.test"));

		// Public domain lookup returns updated white-label branding
		mockMvc.perform(get("/api/v1/public/branding/resolve").param("domain", "portal.mayocare.test"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.companyDisplayName").value("Mayo Care WhiteLabel"))
			.andExpect(jsonPath("$.data.primaryColor").value("#0A66C2"));

		// Duplicate custom domain on Mercy Health returns 409 Conflict
		mockMvc.perform(put("/api/v1/admin/branding/company/{tenantId}", mercyId)
				.with(superAdminJwt())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"companyDisplayName": "Mercy Care",
						"customDomain": "portal.mayocare.test"
					}
					"""))
			.andExpect(status().isConflict());

		// Patch branding as Mayo tenant ADMIN succeeds
		mockMvc.perform(patch("/api/v1/admin/branding/company/{tenantId}", mayoId)
				.with(tenantAdminJwt("mayo-clinic"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"tagline": "Updated Tagline"
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.tagline").value("Updated Tagline"))
			.andExpect(jsonPath("$.data.companyDisplayName").value("Mayo Care WhiteLabel"));

		// Cross-tenant ADMIN access is forbidden
		mockMvc.perform(get("/api/v1/admin/branding/company/{tenantId}", mercyId)
				.with(tenantAdminJwt("mayo-clinic")))
			.andExpect(status().isForbidden());

		// Delete branding is SUPER_ADMIN only
		mockMvc.perform(delete("/api/v1/admin/branding/company/{tenantId}", mayoId)
				.with(tenantAdminJwt("mayo-clinic")))
			.andExpect(status().isForbidden());

		mockMvc.perform(delete("/api/v1/admin/branding/company/{tenantId}", mayoId)
				.with(superAdminJwt()))
			.andExpect(status().isOk());
	}

	@Test
	void portalsFacilitiesDirectoryAndDashboardEndpointsWorkEndToEnd() throws Exception {
		// Initialize all 3 portals (ADMIN, PROVIDER, PATIENT)
		mockMvc.perform(post("/api/v1/admin/company/{tenantId}/portals/initialize", mayoId)
				.with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data", hasSize(3)));

		// Update PATIENT portal settings and modules
		mockMvc.perform(put("/api/v1/admin/company/{tenantId}/portals/PATIENT", mayoId)
				.with(tenantAdminJwt("mayo-clinic"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"portalTitle": "MyMayo Patient Hub",
						"allowSelfRegistration": true,
						"mfaRequired": true,
						"sessionTimeoutMinutes": 45,
						"enabledModules": ["appointments", "telehealth", "billing"]
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.portalTitle").value("MyMayo Patient Hub"))
			.andExpect(jsonPath("$.data.enabledModules", hasSize(3)));

		// Create facility for Mayo Clinic
		String createBody = mockMvc.perform(post("/api/v1/admin/company/{tenantId}/facilities", mayoId)
				.with(tenantAdminJwt("mayo-clinic"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"facilityCode": "mayo-rochester",
						"facilityName": "Mayo Rochester Main",
						"facilityType": "HOSPITAL",
						"npiNumber": "1112223334",
						"city": "Rochester",
						"stateCode": "MN",
						"postalCode": "55905",
						"timezone": "America/Chicago"
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.facilityCode").value("MAYO-ROCHESTER"))
			.andReturn()
			.getResponse()
			.getContentAsString();

		JsonNode createdNode = objectMapper.readTree(createBody);
		UUID facilityId = UUID.fromString(createdNode.path("data").path("id").asString());

		// Duplicate facility code returns 409
		mockMvc.perform(post("/api/v1/admin/company/{tenantId}/facilities", mayoId)
				.with(tenantAdminJwt("mayo-clinic"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"facilityCode": "MAYO-ROCHESTER",
						"facilityName": "Duplicate",
						"facilityType": "CLINIC"
					}
					"""))
			.andExpect(status().isConflict());

		// Tenant directory & aggregated overview work
		mockMvc.perform(get("/api/v1/admin/company").with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(2));

		mockMvc.perform(get("/api/v1/admin/company/{tenantId}/overview", mayoId).with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.tenantCode").value("mayo-clinic"))
			.andExpect(jsonPath("$.data.facilityCount").value(1))
			.andExpect(jsonPath("$.data.portals", hasSize(3)));

		// Dashboard summary is SUPER_ADMIN only
		mockMvc.perform(get("/api/v1/admin/dashboard/summary").with(tenantAdminJwt("mayo-clinic")))
			.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/v1/admin/dashboard/summary").with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalTenants").value(2))
			.andExpect(jsonPath("$.data.totalFacilities").value(1))
			.andExpect(jsonPath("$.data.enabledPortalsByType.PATIENT").value(1));

		// Soft-delete facility removes it from default listing
		mockMvc.perform(delete("/api/v1/admin/company/{tenantId}/facilities/{facilityId}", mayoId, facilityId)
				.with(tenantAdminJwt("mayo-clinic")))
			.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/admin/company/{tenantId}/facilities", mayoId)
				.with(tenantAdminJwt("mayo-clinic")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(0));

		// Unauthenticated access to admin endpoint returns 401
		mockMvc.perform(get("/api/v1/admin/company"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void bootstrapTenant_andResolvePublicPortal_succeedsIdempotently() throws Exception {
		mockMvc.perform(post("/api/v1/admin/company/{tenantId}/bootstrap", mercyId)
				.with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.tenantCode").value("mercy-health"))
			.andExpect(jsonPath("$.data.brandingCreated").value(true))
			.andExpect(jsonPath("$.data.branding.companyDisplayName").value("Mercy Health"))
			.andExpect(jsonPath("$.data.branding.providerPortalUrl").value("https://provider.mercy.deltacare.test"))
			.andExpect(jsonPath("$.data.branding.patientPortalUrl").value("https://patient.mercy.deltacare.test"))
			.andExpect(jsonPath("$.data.portals", hasSize(3)));

		// Second call is idempotent
		mockMvc.perform(post("/api/v1/admin/company/{tenantId}/bootstrap", mercyId)
				.with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.brandingCreated").value(false))
			.andExpect(jsonPath("$.data.portals", hasSize(3)));

		// Unauthenticated white-label portal resolution works for PROVIDER and PATIENT
		mockMvc.perform(get("/api/v1/public/branding/resolve-portal")
				.param("portalType", "PROVIDER")
				.param("domain", "mercy.deltacare.test"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.tenantCode").value("mercy-health"))
			.andExpect(jsonPath("$.data.portalType").value("PROVIDER"))
			.andExpect(jsonPath("$.data.portalEnabled").value(true))
			.andExpect(jsonPath("$.data.companyDisplayName").value("Mercy Health"))
			.andExpect(jsonPath("$.data.portalTitle").value("Mercy Health Provider Portal"));

		mockMvc.perform(get("/api/v1/public/branding/resolve-portal")
				.param("portalType", "PATIENT")
				.param("tenantCode", "mercy-health"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.portalType").value("PATIENT"))
			.andExpect(jsonPath("$.data.portal.allowSelfRegistration").value(true))
			.andExpect(jsonPath("$.data.colorPalette.primary.shades.500").value("#0F4C81"))
			.andExpect(jsonPath("$.data.colorPalette.cssVariables['--brand-primary']").value("#0F4C81"));
	}

	@Test
	void colorPanelSelection_generatesPersistsAndServesThemeCssAcrossPortals() throws Exception {
		// Theme presets endpoint exposes curated healthcare palettes
		mockMvc.perform(get("/api/v1/public/branding/theme-presets"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data", hasSize(6)))
			.andExpect(jsonPath("$.data[0].palette.cssVariables['--brand-primary']").exists());

		// Preview endpoint generates a complete color panel from a single selected hex color
		mockMvc.perform(get("/api/v1/public/branding/color-panel/preview")
				.param("primaryColor", "#0F766E"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.primary.base").value("#0F766E"))
			.andExpect(jsonPath("$.data.primary.contrastText").value("#FFFFFF"))
			.andExpect(jsonPath("$.data.primary.shades.50").exists())
			.andExpect(jsonPath("$.data.primary.shades.950").exists())
			.andExpect(jsonPath("$.data.secondary.base").exists())
			.andExpect(jsonPath("$.data.accent.base").exists())
			.andExpect(jsonPath("$.data.surfaces.sidebarBackground").exists())
			.andExpect(jsonPath("$.data.semantic.success").exists());

		// Bootstrap Mayo Clinic with custom selected color panel
		mockMvc.perform(post("/api/v1/admin/company/{tenantId}/bootstrap", mayoId)
				.with(superAdminJwt())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"themePreset": "EMERALD_HEALTH",
						"primaryColor": "#0D9488"
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.brandingCreated").value(true))
			.andExpect(jsonPath("$.data.branding.themePreset").value("EMERALD_HEALTH"))
			.andExpect(jsonPath("$.data.branding.primaryColor").value("#0D9488"))
			.andExpect(jsonPath("$.data.branding.colorPalette.primary.base").value("#0D9488"))
			.andExpect(jsonPath("$.data.branding.colorPalette.secondary.base").value("#14B8A6"))
			.andExpect(jsonPath("$.data.portals", hasSize(3)));

		// Ready-to-load CSS stylesheet endpoint serves :root variables for portals
		String css = mockMvc.perform(get("/api/v1/public/branding/company/{tenantCode}/theme.css", "mayo-clinic"))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(css.contains("--brand-primary: #0D9488;"));

		// Patching with another preset regenerates the entire color panel
		mockMvc.perform(patch("/api/v1/admin/branding/company/{tenantId}", mayoId)
				.with(tenantAdminJwt("mayo-clinic"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"themePreset": "BURGUNDY_CARE"
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.themePreset").value("BURGUNDY_CARE"))
			.andExpect(jsonPath("$.data.primaryColor").value("#881337"))
			.andExpect(jsonPath("$.data.colorPalette.primary.shades.500").value("#881337"));
	}
}

package com.discovery.healthcare.provider;

import com.discovery.healthcare.provider.client.AdminBrandingFeignClient;
import com.discovery.healthcare.provider.client.AuthUserFeignClient;
import com.discovery.healthcare.provider.dto.response.ApiResponse;
import com.discovery.healthcare.provider.dto.response.PortalBrandingInfo;
import com.discovery.healthcare.provider.repository.ProviderAvailabilityRepository;
import com.discovery.healthcare.provider.repository.ProviderRepository;
import com.discovery.healthcare.provider.tenant.TenantContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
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
class ProviderApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ProviderRepository providerRepository;

	@Autowired
	private ProviderAvailabilityRepository availabilityRepository;

	@MockitoBean
	private AdminBrandingFeignClient adminBrandingFeignClient;

	@MockitoBean
	private AuthUserFeignClient authUserFeignClient;

	@BeforeEach
	void setUp() {
		TenantContext.executeInTenant("mayo-clinic", () -> {
			availabilityRepository.deleteAll();
			providerRepository.deleteAll();
			return null;
		});
		TenantContext.executeInTenant("mercy-health", () -> {
			availabilityRepository.deleteAll();
			providerRepository.deleteAll();
			return null;
		});
		TenantContext.clear();
	}

	private RequestPostProcessor roleJwt(String username, String tenantCode, String role) {
		return jwt()
			.jwt(j -> j
				.subject(username)
				.claim("preferred_username", username)
				.claim("tenant_id", tenantCode)
				.claim("realm_access", Map.of("roles", List.of(role)))
			)
			.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	@Test
	void providerLifecycle_multiTenantIsolation_availability_andPortalContext() throws Exception {
		UUID authId = UUID.randomUUID();
		when(authUserFeignClient.createUser(any())).thenReturn(ApiResponse.ok("ok",
			new AuthUserFeignClient.AuthUserSummary(authId, "mayo-clinic", "dr.smith", "smith@mayo.org", "PROVIDER")
		));
		when(adminBrandingFeignClient.resolvePortal("PROVIDER", "mayo-clinic")).thenReturn(ApiResponse.ok("ok",
			new PortalBrandingInfo(
				"mayo-clinic", "PROVIDER", true, "Mayo Clinic", "Mayo Clinic Provider Portal",
				"Trusted Care", null, null, null, "#003087", "#0066CC", "#00A896",
				"CLINICAL_BLUE", Map.of("cssVariables", Map.of("--brand-primary", "#003087")),
				"mayo.org", "https://provider.mayo.org", "support@mayo.org", null, null,
				"America/Chicago", "en-US",
				new PortalBrandingInfo.PortalSettings(true, false, false, false, 30, List.of("EHR", "APPOINTMENTS"), "Welcome")
			)
		));

		// Admin creates provider WITH auto-provisioned login credentials
		String body = mockMvc.perform(post("/api/v1/providers")
				.with(roleJwt("admin-mayo", "mayo-clinic", "ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"username": "dr.smith",
						"password": "Password@123",
						"provisionLoginAccount": true,
						"providerCode": "PROV-001",
						"npiNumber": "1234567890",
						"firstName": "Alice",
						"lastName": "Smith",
						"email": "smith@mayo.org",
						"providerType": "PHYSICIAN",
						"specialty": "Cardiology",
						"credentials": "MD, FACC",
						"licenseState": "MN",
						"consultationFee": 250.00
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.tenantId").value("mayo-clinic"))
			.andExpect(jsonPath("$.data.authUserId").value(authId.toString()))
			.andExpect(jsonPath("$.data.fullName").value("Alice Smith, MD, FACC"))
			.andReturn().getResponse().getContentAsString();

		UUID providerId = UUID.fromString(objectMapper.readTree(body).path("data").path("id").asString());

		// Duplicate provider code returns 409
		mockMvc.perform(post("/api/v1/providers")
				.with(roleJwt("admin-mayo", "mayo-clinic", "ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"providerCode": "PROV-001",
						"firstName": "Dup",
						"lastName": "Doc",
						"email": "dup@mayo.org",
						"providerType": "PHYSICIAN",
						"specialty": "Cardiology"
					}
					"""))
			.andExpect(status().isConflict());

		// Provider from mayo-clinic logs in and reads /portal-context and /me
		mockMvc.perform(get("/api/v1/providers/portal-context")
				.with(roleJwt("dr.smith", "mayo-clinic", "PROVIDER")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.branding.companyDisplayName").value("Mayo Clinic"))
			.andExpect(jsonPath("$.data.branding.portalTitle").value("Mayo Clinic Provider Portal"))
			.andExpect(jsonPath("$.data.profile.providerCode").value("PROV-001"))
			.andExpect(jsonPath("$.data.summary.totalProviders").value(1));

		mockMvc.perform(get("/api/v1/providers/me")
				.with(roleJwt("dr.smith", "mayo-clinic", "PROVIDER")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.username").value("dr.smith"));

		// Provider replaces own availability schedule
		String slotRes = mockMvc.perform(put("/api/v1/providers/{id}/availability", providerId)
				.with(roleJwt("dr.smith", "mayo-clinic", "PROVIDER"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					[
						{
							"dayOfWeek": "MONDAY",
							"startTime": "09:00",
							"endTime": "17:00",
							"slotDurationMinutes": 30,
							"telehealthAllowed": true
						}
					]
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data", hasSize(1)))
			.andReturn().getResponse().getContentAsString();

		UUID slotId = UUID.fromString(objectMapper.readTree(slotRes).path("data").get(0).path("id").asString());
		mockMvc.perform(delete("/api/v1/providers/{id}/availability/{slotId}", providerId, slotId)
				.with(roleJwt("dr.smith", "mayo-clinic", "PROVIDER")))
			.andExpect(status().isOk());

		// Public white-label provider directory exposes active accepting providers
		mockMvc.perform(get("/api/v1/public/providers")
				.param("tenantCode", "mayo-clinic")
				.param("specialty", "Cardiology"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.content", hasSize(1)))
			.andExpect(jsonPath("$.data.content[0].providerCode").value("PROV-001"));

		// Cross-tenant admin from mercy-health cannot see or access mayo-clinic provider
		mockMvc.perform(get("/api/v1/providers")
				.with(roleJwt("admin-mercy", "mercy-health", "ADMIN")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(0));

		mockMvc.perform(get("/api/v1/providers")
				.param("tenantId", "mayo-clinic")
				.with(roleJwt("admin-mercy", "mercy-health", "ADMIN")))
			.andExpect(status().isForbidden());

		// Status toggle & soft delete
		mockMvc.perform(patch("/api/v1/providers/{id}/status", providerId)
				.with(roleJwt("admin-mayo", "mayo-clinic", "ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"enabled\": false}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.active").value(false));

		mockMvc.perform(delete("/api/v1/providers/{id}", providerId)
				.with(roleJwt("admin-mayo", "mayo-clinic", "ADMIN")))
			.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/providers")
				.with(roleJwt("admin-mayo", "mayo-clinic", "ADMIN")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(0));

		// Unauthenticated access returns 401
		mockMvc.perform(get("/api/v1/providers"))
			.andExpect(status().isUnauthorized());
	}
}

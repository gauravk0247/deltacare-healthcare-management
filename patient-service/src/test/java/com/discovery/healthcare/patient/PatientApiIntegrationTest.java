package com.discovery.healthcare.patient;

import com.discovery.healthcare.patient.client.AdminBrandingFeignClient;
import com.discovery.healthcare.patient.client.AuthUserFeignClient;
import com.discovery.healthcare.patient.client.ProviderFeignClient;
import com.discovery.healthcare.patient.dto.response.ApiResponse;
import com.discovery.healthcare.patient.dto.response.PortalBrandingInfo;
import com.discovery.healthcare.patient.repository.PatientAppointmentRepository;
import com.discovery.healthcare.patient.repository.PatientRepository;
import com.discovery.healthcare.patient.tenant.TenantContext;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestJwtDecoderConfig.class)
class PatientApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private PatientRepository patientRepository;

	@Autowired
	private PatientAppointmentRepository appointmentRepository;

	@MockitoBean
	private AdminBrandingFeignClient adminBrandingFeignClient;

	@MockitoBean
	private AuthUserFeignClient authUserFeignClient;

	@MockitoBean
	private ProviderFeignClient providerFeignClient;

	@BeforeEach
	void setUp() {
		TenantContext.executeInTenant("mayo-clinic", () -> {
			appointmentRepository.deleteAll();
			patientRepository.deleteAll();
			return null;
		});
		TenantContext.executeInTenant("mercy-health", () -> {
			appointmentRepository.deleteAll();
			patientRepository.deleteAll();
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
	void patientLifecycle_portalContext_appointments_rbac_andMultiTenantIsolation() throws Exception {
		UUID authId = UUID.randomUUID();
		UUID providerId = UUID.randomUUID();

		when(authUserFeignClient.createPatientUser(any())).thenReturn(ApiResponse.ok("ok",
			new AuthUserFeignClient.AuthUserSummary(authId, "mayo-clinic", "jane.doe", "jane@example.com", "PATIENT")
		));
		when(adminBrandingFeignClient.resolvePortal("PATIENT", "mayo-clinic")).thenReturn(ApiResponse.ok("ok",
			new PortalBrandingInfo(
				"mayo-clinic", "PATIENT", true, "Mayo Clinic", "Mayo Clinic Patient Portal",
				"Your health, connected", null, null, null, "#003087", "#0066CC", "#00A896",
				"CLINICAL_BLUE", Map.of("cssVariables", Map.of("--brand-primary", "#003087")),
				"mayo.org", "https://patient.mayo.org", "support@mayo.org", null, null,
				"America/Chicago", "en-US",
				new PortalBrandingInfo.PortalSettings(true, true, false, false, 60, List.of("APPOINTMENTS", "TELEHEALTH"), "Welcome")
			)
		));
		when(providerFeignClient.getProviderById(providerId, "mayo-clinic")).thenReturn(ApiResponse.ok("ok",
			new ProviderFeignClient.ProviderSummary(providerId, "mayo-clinic", "Alice Smith, MD", "Cardiology", true)
		));

		// Admin creates patient with auto-provisioned login account & auto-generated MRN
		String createBody = mockMvc.perform(post("/api/v1/patients")
				.with(roleJwt("admin-mayo", "mayo-clinic", "ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"username": "jane.doe",
						"password": "Password@123",
						"provisionLoginAccount": true,
						"firstName": "Jane",
						"lastName": "Doe",
						"dateOfBirth": "1990-05-14",
						"gender": "FEMALE",
						"email": "jane@example.com",
						"phone": "555-0100",
						"stateCode": "MN",
						"insuranceProvider": "BlueCross",
						"primaryProviderId": "%s"
					}
					""".formatted(providerId)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.tenantId").value("mayo-clinic"))
			.andExpect(jsonPath("$.data.authUserId").value(authId.toString()))
			.andExpect(jsonPath("$.data.mrn").isNotEmpty())
			.andReturn().getResponse().getContentAsString();

		UUID patientId = UUID.fromString(objectMapper.readTree(createBody).path("data").path("id").asString());

		// Second patient (to test patient-to-patient isolation)
		String otherBody = mockMvc.perform(post("/api/v1/patients")
				.with(roleJwt("admin-mayo", "mayo-clinic", "ADMIN"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"username": "bob.patient",
						"firstName": "Bob",
						"lastName": "Miller",
						"email": "bob@example.com"
					}
					"""))
			.andExpect(status().isCreated())
			.andReturn().getResponse().getContentAsString();
		UUID otherPatientId = UUID.fromString(objectMapper.readTree(otherBody).path("data").path("id").asString());

		// Patient logs in and views own white-label portal context & profile
		mockMvc.perform(get("/api/v1/patients/portal-context")
				.with(roleJwt("jane.doe", "mayo-clinic", "PATIENT")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.branding.companyDisplayName").value("Mayo Clinic"))
			.andExpect(jsonPath("$.data.branding.portalTitle").value("Mayo Clinic Patient Portal"))
			.andExpect(jsonPath("$.data.profile.username").value("jane.doe"));

		// Patient cannot read another patient's record
		mockMvc.perform(get("/api/v1/patients/{id}", otherPatientId)
				.with(roleJwt("jane.doe", "mayo-clinic", "PATIENT")))
			.andExpect(status().isForbidden());

		// Patient cannot list all patients
		mockMvc.perform(get("/api/v1/patients")
				.with(roleJwt("jane.doe", "mayo-clinic", "PATIENT")))
			.andExpect(status().isForbidden());

		// Patient books an appointment with a provider (provider name resolved via Feign!)
		String apptBody = mockMvc.perform(post("/api/v1/patients/me/appointments")
				.with(roleJwt("jane.doe", "mayo-clinic", "PATIENT"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"providerId": "%s",
						"appointmentType": "TELEHEALTH",
						"scheduledStart": "2026-12-30T15:00:00Z",
						"scheduledEnd": "2026-12-30T15:30:00Z",
						"reasonForVisit": "Annual cardiology checkup"
					}
					""".formatted(providerId)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.providerName").value("Alice Smith, MD"))
			.andExpect(jsonPath("$.data.status").value("SCHEDULED"))
			.andReturn().getResponse().getContentAsString();

		UUID apptId = UUID.fromString(objectMapper.readTree(apptBody).path("data").path("id").asString());

		// Patient sees own upcoming appointment
		mockMvc.perform(get("/api/v1/patients/me/appointments")
				.with(roleJwt("jane.doe", "mayo-clinic", "PATIENT")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.content", hasSize(1)));

		// Patient cannot mark appointment COMPLETED (only CANCELLED)
		mockMvc.perform(patch("/api/v1/patients/appointments/{id}/status", apptId)
				.with(roleJwt("jane.doe", "mayo-clinic", "PATIENT"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\": \"COMPLETED\"}"))
			.andExpect(status().isForbidden());

		// Patient cancels own appointment
		mockMvc.perform(patch("/api/v1/patients/appointments/{id}/status", apptId)
				.with(roleJwt("jane.doe", "mayo-clinic", "PATIENT"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\": \"CANCELLED\", \"cancellationReason\": \"Schedule conflict\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.status").value("CANCELLED"));

		// Cross-tenant admin from mercy-health cannot see mayo-clinic patients
		mockMvc.perform(get("/api/v1/patients")
				.with(roleJwt("admin-mercy", "mercy-health", "ADMIN")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(0));

		// Dashboard summary reflects 2 patients and 1 cancelled appointment in mayo-clinic
		mockMvc.perform(get("/api/v1/patients/dashboard/summary")
				.with(roleJwt("admin-mayo", "mayo-clinic", "ADMIN")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalPatients").value(2))
			.andExpect(jsonPath("$.data.cancelledAppointments").value(1));

		// Admin soft deletes patient
		mockMvc.perform(delete("/api/v1/patients/{id}", patientId)
				.with(roleJwt("admin-mayo", "mayo-clinic", "ADMIN")))
			.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/patients")
				.with(roleJwt("admin-mayo", "mayo-clinic", "ADMIN")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(1));

		// Unauthenticated access returns 401
		mockMvc.perform(get("/api/v1/patients/me"))
			.andExpect(status().isUnauthorized());
	}
}

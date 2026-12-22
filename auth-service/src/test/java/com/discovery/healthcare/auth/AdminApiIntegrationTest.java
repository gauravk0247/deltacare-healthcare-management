package com.discovery.healthcare.auth;

import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.entity.UserAccount;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.repository.UserAccountRepository;
import com.discovery.healthcare.auth.tenant.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserAccountRepository userAccountRepository;

	@Autowired
	private TenantRepository tenantRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	private UUID superAdminId;
	private UUID platformAdmin1Id;
	private UUID platformAdmin2Id;
	private UUID mayoTenantId;
	private UUID mayoAdmin1Id;
	private UUID mayoAdmin2Id;
	private UUID mayoPatientId;
	private UUID clevelandAdminId;

	@BeforeEach
	void setUp() {
		TenantContext.clear();
		TenantContext.runInTenant(TenantContext.PLATFORM_TENANT_ID, () -> userAccountRepository.deleteAll());
		TenantContext.runInTenant("mayo-clinic", () -> userAccountRepository.deleteAll());
		TenantContext.runInTenant("cleveland-clinic", () -> userAccountRepository.deleteAll());
		tenantRepository.deleteAll();

		Tenant mayo = tenantRepository.save(Tenant.builder()
			.tenantCode("mayo-clinic")
			.organizationName("Mayo Clinic")
			.domain("mayo.org")
			.npiNumber("1234567890")
			.stateCode("MN")
			.contactEmail("ops@mayo.org")
			.active(true)
			.build());
		mayoTenantId = mayo.getId();

		tenantRepository.save(Tenant.builder()
			.tenantCode("cleveland-clinic")
			.organizationName("Cleveland Clinic")
			.domain("cleveland.org")
			.npiNumber("9876543210")
			.stateCode("OH")
			.contactEmail("ops@cleveland.org")
			.active(true)
			.build());

		String hash = passwordEncoder.encode("StrongPass@123");

		superAdminId = saveUser(TenantContext.PLATFORM_TENANT_ID, "superadmin", "superadmin@deltacare.com", "System Super Admin", Role.SUPER_ADMIN, hash, true);
		platformAdmin1Id = saveUser(TenantContext.PLATFORM_TENANT_ID, "plat_admin1", "plat1@deltacare.com", "Platform Admin One", Role.ADMIN, hash, true);
		platformAdmin2Id = saveUser(TenantContext.PLATFORM_TENANT_ID, "plat_admin2", "plat2@deltacare.com", "Platform Admin Two", Role.ADMIN, hash, false);

		mayoAdmin1Id = saveUser("mayo-clinic", "mayo_admin1", "admin1@mayo.org", "Mayo Admin One", Role.ADMIN, hash, true);
		mayoAdmin2Id = saveUser("mayo-clinic", "mayo_admin2", "admin2@mayo.org", "Mayo Admin Two", Role.ADMIN, hash, true);
		mayoPatientId = saveUser("mayo-clinic", "mayo_patient", "patient@mayo.org", "Mayo Patient", Role.PATIENT, hash, true);

		clevelandAdminId = saveUser("cleveland-clinic", "cleve_admin1", "admin1@cleveland.org", "Cleveland Admin One", Role.ADMIN, hash, true);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void unauthenticatedAndNonAdminRequestsAreRejected() throws Exception {
		mockMvc.perform(get("/api/v1/admin/admins"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.success").value(false));

		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("mayo_patient", "mayo-clinic", Role.PATIENT)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success").value(false));

		mockMvc.perform(get("/api/v1/tenants")
				.with(jwtFor("plat_admin1", TenantContext.PLATFORM_TENANT_ID, Role.ADMIN)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void superAdminCanCreateGetListUpdatePatchResetPasswordAndDeleteAdmins() throws Exception {
		// Create new admin in PLATFORM
		String createBody = """
			{
			  "username": "plat_admin3",
			  "email": "Plat3@DeltaCare.com",
			  "password": "InitialPassword@123",
			  "fullName": "Platform Admin Three"
			}
			""";

		String createResponse = mockMvc.perform(post("/api/v1/admin/admins")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content(createBody))
			.andExpect(status().isCreated())
			.andExpect(header().exists("Location"))
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.username").value("plat_admin3"))
			.andExpect(jsonPath("$.data.email").value("plat3@deltacare.com"))
			.andExpect(jsonPath("$.data.role").value("ADMIN"))
			.andExpect(jsonPath("$.data.tenantId").value("PLATFORM"))
			.andExpect(jsonPath("$.data.enabled").value(true))
			.andReturn().getResponse().getContentAsString();

		JsonNode createdNode = objectMapper.readTree(createResponse);
		UUID createdId = UUID.fromString(createdNode.path("data").path("id").asString());

		// Duplicate username returns 409 Conflict
		mockMvc.perform(post("/api/v1/admin/admins")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content(createBody))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.success").value(false));

		// List all admins across all tenants (default for SUPER_ADMIN excludes SUPER_ADMIN)
		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(6))
			.andExpect(jsonPath("$.data.content", hasSize(6)));

		// List with includeSuperAdmin=true + search + pagination
		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.param("includeSuperAdmin", "true")
				.param("search", "plat")
				.param("sortBy", "username")
				.param("sortDir", "asc")
				.param("page", "0")
				.param("size", "2"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(3))
			.andExpect(jsonPath("$.data.totalPages").value(2))
			.andExpect(jsonPath("$.data.first").value(true))
			.andExpect(jsonPath("$.data.last").value(false))
			.andExpect(jsonPath("$.data.content[0].username").value("plat_admin1"))
			.andExpect(jsonPath("$.data.content[1].username").value("plat_admin2"));

		// Filter by enabled=false
		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.param("enabled", "false"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(1))
			.andExpect(jsonPath("$.data.content[0].username").value("plat_admin2"));

		// Invalid sortBy returns 400 Bad Request
		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.param("sortBy", "nonexistent_col"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.success").value(false));

		// Cross-tenant GET without tenantId resolves automatically for SUPER_ADMIN
		mockMvc.perform(get("/api/v1/admin/admins/{id}", mayoAdmin1Id)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.username").value("mayo_admin1"))
			.andExpect(jsonPath("$.data.tenantId").value("mayo-clinic"));

		// Non-admin UUID returns 404 on /admins endpoint
		mockMvc.perform(get("/api/v1/admin/admins/{id}", mayoPatientId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isNotFound());

		// Invalid UUID returns 400 Bad Request (not 500)
		mockMvc.perform(get("/api/v1/admin/admins/not-a-uuid")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isBadRequest());

		// PUT update
		mockMvc.perform(put("/api/v1/admin/admins/{id}", createdId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "email": "plat3.updated@deltacare.com",
					  "fullName": "Platform Admin Three Updated",
					  "enabled": true
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.email").value("plat3.updated@deltacare.com"))
			.andExpect(jsonPath("$.data.fullName").value("Platform Admin Three Updated"));

		// PATCH partial update
		mockMvc.perform(patch("/api/v1/admin/admins/{id}", createdId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{ "fullName": "Platform Admin Three Patched" }
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.email").value("plat3.updated@deltacare.com"))
			.andExpect(jsonPath("$.data.fullName").value("Platform Admin Three Patched"));

		// PATCH status disable
		mockMvc.perform(patch("/api/v1/admin/admins/{id}/status", createdId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{ "enabled": false }
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.enabled").value(false));

		// PATCH password reset
		mockMvc.perform(patch("/api/v1/admin/admins/{id}/password", createdId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{ "newPassword": "ResetPassword@456" }
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true));

		TenantContext.runInTenant(TenantContext.PLATFORM_TENANT_ID, () -> {
			UserAccount reloaded = userAccountRepository.findById(createdId).orElseThrow();
			assertThat(passwordEncoder.matches("ResetPassword@456", reloaded.getPasswordHash())).isTrue();
		});

		// Protect singleton SUPER_ADMIN from modification & deletion
		mockMvc.perform(patch("/api/v1/admin/admins/{id}/status", superAdminId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{ "enabled": false }
					"""))
			.andExpect(status().isForbidden());

		mockMvc.perform(delete("/api/v1/admin/admins/{id}", superAdminId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isForbidden());

		// DELETE created admin (soft delete)
		mockMvc.perform(delete("/api/v1/admin/admins/{id}", createdId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true));

		// Soft-deleted admin is hidden from default GET and list endpoints
		mockMvc.perform(get("/api/v1/admin/admins/{id}", createdId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isNotFound());

		// Record remains in database with deleted=true, enabled=false, deletedAt set
		TenantContext.runInTenant(TenantContext.PLATFORM_TENANT_ID, () -> {
			UserAccount softDeleted = userAccountRepository.findById(createdId).orElseThrow();
			assertThat(softDeleted.isDeleted()).isTrue();
			assertThat(softDeleted.isEnabled()).isFalse();
			assertThat(softDeleted.getDeletedAt()).isNotNull();
		});

		// Default list hides soft-deleted admin; includeDeleted=true returns it
		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(5));

		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.param("includeDeleted", "true"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(6));

		// Deleting an already soft-deleted admin returns 404
		mockMvc.perform(delete("/api/v1/admin/admins/{id}", createdId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isNotFound());
	}

	@Test
	void adminCanSeeOtherAdminsInOwnScopeButCannotCrossTenantBoundaries() throws Exception {
		// PLATFORM ADMIN sees fellow PLATFORM admins in the superadmin panel
		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("plat_admin1", TenantContext.PLATFORM_TENANT_ID, Role.ADMIN)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(2))
			.andExpect(jsonPath("$.data.content[*].username", containsInAnyOrder("plat_admin1", "plat_admin2")));

		// PLATFORM ADMIN cannot pass allTenants=true or another tenantId
		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("plat_admin1", TenantContext.PLATFORM_TENANT_ID, Role.ADMIN))
				.param("allTenants", "true"))
			.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("plat_admin1", TenantContext.PLATFORM_TENANT_ID, Role.ADMIN))
				.param("tenantId", "mayo-clinic"))
			.andExpect(status().isForbidden());

		// Mayo ADMIN sees fellow Mayo admins only (not Cleveland, not PLATFORM)
		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("mayo_admin1", "mayo-clinic", Role.ADMIN)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(2))
			.andExpect(jsonPath("$.data.content[*].username", containsInAnyOrder("mayo_admin1", "mayo_admin2")));

		// Mayo ADMIN cannot see Cleveland admin by ID
		mockMvc.perform(get("/api/v1/admin/admins/{id}", clevelandAdminId)
				.with(jwtFor("mayo_admin1", "mayo-clinic", Role.ADMIN)))
			.andExpect(status().isNotFound());

		// Admin cannot disable or delete self
		mockMvc.perform(patch("/api/v1/admin/admins/{id}/status", mayoAdmin1Id)
				.with(jwtFor("mayo_admin1", "mayo-clinic", Role.ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{ "enabled": false }
					"""))
			.andExpect(status().isForbidden());

		mockMvc.perform(delete("/api/v1/admin/admins/{id}", mayoAdmin1Id)
				.with(jwtFor("mayo_admin1", "mayo-clinic", Role.ADMIN)))
			.andExpect(status().isForbidden());

		// PLATFORM ADMIN cannot modify or delete SUPER_ADMIN
		mockMvc.perform(delete("/api/v1/admin/admins/{id}", superAdminId)
				.with(jwtFor("plat_admin1", TenantContext.PLATFORM_TENANT_ID, Role.ADMIN)))
			.andExpect(status().isForbidden());
	}

	@Test
	void usersEndpointsSupportFilteringUpdateAndValidationErrors() throws Exception {
		// Invalid role enum returns 400 Bad Request (not 500)
		mockMvc.perform(post("/api/v1/admin/users")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "username": "bad_role_user",
					  "email": "bad@mayo.org",
					  "password": "StrongPassword@123",
					  "fullName": "Bad Role",
					  "role": "WIZARD",
					  "tenantId": "mayo-clinic"
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.success").value(false));

		// Cross-tenant create by SUPER_ADMIN into mayo-clinic actually stores in mayo-clinic
		String tenantAdminCreateResp = mockMvc.perform(post("/api/v1/admin/admins")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "username": "mayo_admin3",
					  "email": "admin3@mayo.org",
					  "password": "StrongPassword@123",
					  "fullName": "Mayo Admin Three",
					  "tenantId": "mayo-clinic"
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.tenantId").value("mayo-clinic"))
			.andExpect(jsonPath("$.data.createdBy").value(superAdminId.toString()))
			.andReturn().getResponse().getContentAsString();
		UUID mayoAdmin3Id = UUID.fromString(objectMapper.readTree(tenantAdminCreateResp).path("data").path("id").asString());

		mockMvc.perform(get("/api/v1/admin/admins")
				.with(jwtFor("mayo_admin1", "mayo-clinic", Role.ADMIN)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(3));

		mockMvc.perform(delete("/api/v1/admin/admins/{id}", mayoAdmin3Id)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isOk());

		// Filter users by role=PATIENT
		mockMvc.perform(get("/api/v1/admin/users")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.param("tenantId", "mayo-clinic")
				.param("role", "PATIENT"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data", hasSize(1)))
			.andExpect(jsonPath("$.data[0].username").value("mayo_patient"));

		// Verify mayoAdmin3 is still in DB as soft-deleted and visible with includeDeleted=true
		mockMvc.perform(get("/api/v1/admin/users")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.param("tenantId", "mayo-clinic")
				.param("includeDeleted", "true"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data", hasSize(4)));

		mockMvc.perform(get("/api/v1/admin/users")
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.param("tenantId", "mayo-clinic"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data", hasSize(3)));

		// Update user profile + role
		mockMvc.perform(patch("/api/v1/admin/users/{id}", mayoPatientId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{ "fullName": "Mayo Patient Updated", "role": "STAFF" }
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.fullName").value("Mayo Patient Updated"))
			.andExpect(jsonPath("$.data.role").value("STAFF"));

		// Tenant CRUD by SUPER_ADMIN
		mockMvc.perform(get("/api/v1/tenants/id/{id}", mayoTenantId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.tenantCode").value("mayo-clinic"));

		mockMvc.perform(put("/api/v1/tenants/{id}", mayoTenantId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "organizationName": "Mayo Clinic Enterprise",
					  "domain": "mayo.org",
					  "npiNumber": "1234567890",
					  "stateCode": "MN",
					  "contactEmail": "enterprise@mayo.org"
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.organizationName").value("Mayo Clinic Enterprise"))
			.andExpect(jsonPath("$.data.contactEmail").value("enterprise@mayo.org"));

		mockMvc.perform(patch("/api/v1/tenants/{id}/status", mayoTenantId)
				.with(jwtFor("superadmin", TenantContext.PLATFORM_TENANT_ID, Role.SUPER_ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{ "enabled": false }
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.active").value(false));
	}

	private RequestPostProcessor jwtFor(String username, String tenantId, Role role) {
		return jwt()
			.jwt(builder -> builder
				.subject(username)
				.claim("preferred_username", username)
				.claim("tenant_id", tenantId)
				.claim("realm_access", Map.of("roles", List.of(role.name()))))
			.authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority(role.authority()));
	}

	private UUID saveUser(
		String tenantId,
		String username,
		String email,
		String fullName,
		Role role,
		String passwordHash,
		boolean enabled
	) {
		return TenantContext.executeInTenant(tenantId, () ->
			userAccountRepository.save(UserAccount.builder()
				.tenantId(tenantId)
				.username(username)
				.email(email)
				.fullName(fullName)
				.passwordHash(passwordHash)
				.role(role)
				.enabled(enabled)
				.build()).getId()
		);
	}
}

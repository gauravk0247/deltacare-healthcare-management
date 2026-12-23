package com.discovery.healthcare.admin;

import com.discovery.healthcare.admin.config.LiquibaseMigrationProperties;
import com.discovery.healthcare.admin.entity.MigrationStatus;
import com.discovery.healthcare.admin.mapper.MigrationHistoryMapper;
import com.discovery.healthcare.admin.repository.TenantMigrationHistoryRepository;
import com.discovery.healthcare.admin.repository.TenantRecordRepository;
import com.discovery.healthcare.admin.service.impl.LiquibaseMigrationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestJwtDecoderConfig.class)
class MigrationControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private DataSource dataSource;

	@Autowired
	private TenantRecordRepository tenantRecordRepository;

	@Autowired
	private TenantMigrationHistoryRepository historyRepository;

	@Autowired
	private MigrationHistoryMapper migrationHistoryMapper;

	private UUID activeTenantId;
	private UUID inactiveTenantId;

	private RequestPostProcessor superAdminJwt() {
		return jwt()
			.jwt(j -> j
				.claim("preferred_username", "superadmin")
				.claim("tenant_id", "PLATFORM")
				.claim("realm_access", Map.of("roles", List.of("SUPER_ADMIN")))
			)
			.authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
	}

	@BeforeEach
	void setUp() {
		historyRepository.deleteAll();
		jdbcTemplate.update("DELETE FROM tenant_facilities");
		jdbcTemplate.update("DELETE FROM tenant_portal_configs");
		jdbcTemplate.update("DELETE FROM tenant_branding");
		jdbcTemplate.update("DELETE FROM tenants");

		activeTenantId = UUID.randomUUID();
		inactiveTenantId = UUID.randomUUID();
		Timestamp now = Timestamp.from(Instant.now());

		jdbcTemplate.update(
			"""
			INSERT INTO tenants (id, tenant_code, organization_name, domain, contact_email, active, created_at, updated_at)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?)
			""",
			activeTenantId, "acme-clinic", "Acme Clinic", "acme.deltacare.test", "ops@acme.test", true, now, now
		);
		jdbcTemplate.update(
			"""
			INSERT INTO tenants (id, tenant_code, organization_name, domain, contact_email, active, created_at, updated_at)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?)
			""",
			inactiveTenantId, "old-clinic", "Old Clinic", "old.deltacare.test", "ops@old.test", false, now, now
		);
	}

	@Test
	void liquibaseCreatesAllBaselineTablesOnStartup() {
		Integer tenantsCount = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM information_schema.tables WHERE LOWER(table_schema) = 'public' AND LOWER(table_name) = 'tenants'",
			Integer.class
		);
		Integer authUsersCount = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM information_schema.tables WHERE LOWER(table_schema) = 'public' AND LOWER(table_name) = 'auth_users'",
			Integer.class
		);
		Integer historyCount = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM information_schema.tables WHERE LOWER(table_schema) = 'public' AND LOWER(table_name) = 'tenant_migration_history'",
			Integer.class
		);

		assertThat(tenantsCount).isEqualTo(1);
		assertThat(authUsersCount).isEqualTo(1);
		assertThat(historyCount).isEqualTo(1);
	}

	@Test
	void applyAllRunsPlatformAndActiveTenantsAndRecordsHistory() throws Exception {
		mockMvc.perform(post("/api/v1/admin/migrations/apply-all").with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.strategy").value("DISCRIMINATOR"))
			.andExpect(jsonPath("$.data.platformResult.status").value("UP_TO_DATE"))
			.andExpect(jsonPath("$.data.totalTenants").value(1))
			.andExpect(jsonPath("$.data.upToDateCount").value(1))
			.andExpect(jsonPath("$.data.failedCount").value(0))
			.andExpect(jsonPath("$.data.tenantResults[0].tenantId").value(activeTenantId.toString()))
			.andExpect(jsonPath("$.data.tenantResults[0].tenantCode").value("acme-clinic"));

		assertThat(historyRepository.count()).isEqualTo(2);
	}

	@Test
	void applyForSingleTenantValidatesTenantStateAndUuid() throws Exception {
		mockMvc.perform(post("/api/v1/admin/migrations/tenants/{tenantId}/apply", activeTenantId).with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.tenantId").value(activeTenantId.toString()))
			.andExpect(jsonPath("$.data.status").value("UP_TO_DATE"));

		mockMvc.perform(post("/api/v1/admin/migrations/tenants/{tenantId}/apply", inactiveTenantId).with(superAdminJwt()))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.success").value(false));

		mockMvc.perform(post("/api/v1/admin/migrations/tenants/{tenantId}/apply", inactiveTenantId)
				.param("force", "true")
				.with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.tenantId").value(inactiveTenantId.toString()));

		mockMvc.perform(post("/api/v1/admin/migrations/tenants/{tenantId}/apply", UUID.randomUUID()).with(superAdminJwt()))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.success").value(false));

		mockMvc.perform(post("/api/v1/admin/migrations/tenants/not-a-uuid/apply").with(superAdminJwt()))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void schemaStrategyCreatesIsolatedTenantSchemaWithoutDuplicatingTenantsTable() {
		LiquibaseMigrationProperties schemaProps = new LiquibaseMigrationProperties(
			LiquibaseMigrationProperties.TenantStrategy.SCHEMA,
			"classpath:db/changelog/db.changelog-master.yaml",
			"classpath:db/changelog/db.changelog-tenant.yaml",
			"PUBLIC",
			"tenant_"
		);
		LiquibaseMigrationServiceImpl schemaService = new LiquibaseMigrationServiceImpl(
			dataSource, schemaProps, tenantRecordRepository, historyRepository, migrationHistoryMapper
		);

		var result = schemaService.applyForTenant(activeTenantId, false);
		assertThat(result.status()).isEqualTo(MigrationStatus.SUCCESS);
		assertThat(result.targetSchema()).isEqualTo("tenant_acme_clinic");
		assertThat(result.appliedChangesets()).isGreaterThan(0);

		Integer authUsersInTenantSchema = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM information_schema.tables WHERE LOWER(table_schema) = 'tenant_acme_clinic' AND LOWER(table_name) = 'auth_users'",
			Integer.class
		);
		Integer tenantsInTenantSchema = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM information_schema.tables WHERE LOWER(table_schema) = 'tenant_acme_clinic' AND LOWER(table_name) = 'tenants'",
			Integer.class
		);

		assertThat(authUsersInTenantSchema).isEqualTo(1);
		assertThat(tenantsInTenantSchema).isEqualTo(0);

		var secondRun = schemaService.applyForTenant(activeTenantId, false);
		assertThat(secondRun.status()).isEqualTo(MigrationStatus.UP_TO_DATE);
		assertThat(secondRun.appliedChangesets()).isZero();
	}

	@Test
	void historyEndpointsReturnFilteredAndPaginatedRecords() throws Exception {
		mockMvc.perform(post("/api/v1/admin/migrations/apply-all").with(superAdminJwt()))
			.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/admin/migrations/history").with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.totalElements").value(2));

		mockMvc.perform(get("/api/v1/admin/migrations/tenants/{tenantId}/history", activeTenantId).with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.totalElements").value(1))
			.andExpect(jsonPath("$.data.content[0].tenantCode").value("acme-clinic"));

		mockMvc.perform(get("/api/v1/admin/migrations/history")
				.param("status", "UP_TO_DATE")
				.param("page", "0")
				.param("size", "1")
				.with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.content.length()").value(1))
			.andExpect(jsonPath("$.data.totalElements").value(2));

		UUID existingHistoryId = historyRepository.findAll().getFirst().getId();
		mockMvc.perform(get("/api/v1/admin/migrations/history/{id}", existingHistoryId).with(superAdminJwt()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.id").value(existingHistoryId.toString()));

		mockMvc.perform(get("/api/v1/admin/migrations/history/{id}", UUID.randomUUID()).with(superAdminJwt()))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void liquibaseSeedsSuperAdminAndSkipsCreatingSeparatePlatformSchema() {
		Integer superAdminCount = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM auth_users WHERE tenant_id = 'PLATFORM' AND role = 'SUPER_ADMIN'",
			Integer.class
		);
		assertThat(superAdminCount).isEqualTo(1);

		Integer keycloakRealmCol = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM information_schema.columns WHERE LOWER(table_schema) = 'public' AND LOWER(table_name) = 'tenants' AND LOWER(column_name) = 'keycloak_realm'",
			Integer.class
		);
		assertThat(keycloakRealmCol).isEqualTo(1);

		Timestamp now = Timestamp.from(Instant.now());
		jdbcTemplate.update(
			"""
			INSERT INTO tenants (id, tenant_code, organization_name, domain, contact_email, keycloak_realm, active, created_at, updated_at)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
			""",
			UUID.fromString("00000000-0000-0000-0000-000000000001"),
			"PLATFORM",
			"DeltaCare Platform",
			"platform.deltacare.local",
			"superadmin@deltacare.com",
			"master",
			true,
			now,
			now
		);

		LiquibaseMigrationProperties schemaProps = new LiquibaseMigrationProperties(
			LiquibaseMigrationProperties.TenantStrategy.SCHEMA,
			"classpath:db/changelog/db.changelog-master.yaml",
			"classpath:db/changelog/db.changelog-tenant.yaml",
			"PUBLIC",
			"tenant_"
		);
		LiquibaseMigrationServiceImpl schemaService = new LiquibaseMigrationServiceImpl(
			dataSource, schemaProps, tenantRecordRepository, historyRepository, migrationHistoryMapper
		);

		try {
			var bulk = schemaService.applyAll(false);
			assertThat(bulk.tenantResults())
				.extracting(r -> r.tenantCode())
				.doesNotContain("PLATFORM")
				.containsExactly("acme-clinic");

			Integer platformSchemaCount = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM information_schema.schemata WHERE LOWER(schema_name) = 'tenant_platform'",
				Integer.class
			);
			assertThat(platformSchemaCount).isZero();
		} finally {
			jdbcTemplate.execute("DROP SCHEMA IF EXISTS tenant_acme_clinic CASCADE");
		}
	}
}

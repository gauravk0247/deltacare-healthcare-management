package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.client.AdminBootstrapClient;
import com.discovery.healthcare.auth.client.AdminMigrationClient;
import com.discovery.healthcare.auth.client.TenantBootstrapResult;
import com.discovery.healthcare.auth.client.TenantSchemaProvisionResult;
import com.discovery.healthcare.auth.config.KeycloakProperties;
import com.discovery.healthcare.auth.config.ServiceClientProperties;
import com.discovery.healthcare.auth.dto.request.CreateTenantRequest;
import com.discovery.healthcare.auth.dto.request.UpdateTenantRequest;
import com.discovery.healthcare.auth.dto.response.TenantResponse;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.exception.DuplicateResourceException;
import com.discovery.healthcare.auth.mapper.TenantMapper;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.service.AdminManagementService;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantServiceImplTest {

	@Mock
	private TenantRepository tenantRepository;

	@Mock
	private KeycloakIdentityService keycloakIdentityService;

	@Mock
	private AdminMigrationClient adminMigrationClient;

	@Mock
	private AdminBootstrapClient adminBootstrapClient;

	@Mock
	private AdminManagementService adminManagementService;

	@Mock
	private TransactionTemplate transactionTemplate;

	private KeycloakProperties keycloakProperties;
	private ServiceClientProperties serviceClientProperties;

	@BeforeEach
	void setUp() {
		keycloakProperties = new KeycloakProperties(
			false, "http://localhost:8090", "deltacare", "client", "secret",
			"master", "admin-cli", "admin", "admin"
		);
		serviceClientProperties = new ServiceClientProperties("", "", true, false);
		lenient().when(transactionTemplate.execute(any())).thenAnswer(inv -> {
			@SuppressWarnings("unchecked")
			TransactionCallback<Tenant> callback = inv.getArgument(0);
			return callback.doInTransaction(mock(TransactionStatus.class));
		});
	}

	@Test
	void createTenant_commitsTenantAndProvisionsSchemaViaAdminService() {
		TenantServiceImpl service = new TenantServiceImpl(
			tenantRepository,
			keycloakIdentityService,
			keycloakProperties,
			serviceClientProperties,
			adminMigrationClient,
			adminBootstrapClient,
			adminManagementService,
			transactionTemplate,
			new TenantMapper()
		);

		UUID tenantId = UUID.randomUUID();
		Instant now = Instant.now();
		when(tenantRepository.existsByTenantCodeIgnoreCase("mayo-clinic")).thenReturn(false);
		when(tenantRepository.existsByDomainIgnoreCase("mayo.org")).thenReturn(false);
		when(tenantRepository.saveAndFlush(any(Tenant.class))).thenAnswer(inv -> {
			Tenant t = inv.getArgument(0);
			t.setId(tenantId);
			t.setCreatedAt(now);
			t.setUpdatedAt(now);
			return t;
		});
		when(adminMigrationClient.provisionTenantSchema(tenantId, "mayo-clinic"))
			.thenReturn(new TenantSchemaProvisionResult("tenant_mayo_clinic", "SUCCESS", 5, null));
		when(adminBootstrapClient.bootstrapTenant(tenantId, "mayo-clinic", null))
			.thenReturn(new TenantBootstrapResult(
				tenantId,
				"mayo-clinic",
				true,
				new TenantBootstrapResult.BrandingSummary("CLINICAL_BLUE", "#0F4C81", "#1E88E5", "#00A896", java.util.Map.of()),
				List.of(
					new TenantBootstrapResult.PortalSummary("ADMIN", true, false, "Mayo Admin", "https://admin.mayo.org"),
					new TenantBootstrapResult.PortalSummary("PROVIDER", true, false, "Mayo Provider", "https://provider.mayo.org"),
					new TenantBootstrapResult.PortalSummary("PATIENT", true, true, "Mayo Patient", "https://patient.mayo.org")
				),
				null
			));

		TenantResponse response = service.createTenant(new CreateTenantRequest(
			"mayo-clinic", "Mayo Clinic", "mayo.org", "1234567890", "MN", "admin@mayo.org"
		));

		assertEquals(tenantId, response.id());
		assertEquals("mayo-clinic", response.tenantCode());
		assertEquals("tenant_mayo_clinic", response.schemaName());
		assertEquals("SUCCESS", response.schemaMigrationStatus());
		assertTrue(Boolean.TRUE.equals(response.brandingInitialized()));
		assertEquals(3, response.portalsInitialized());
		assertEquals("CLINICAL_BLUE", response.themePreset());
		assertEquals("#0F4C81", response.primaryColor());
		verify(adminMigrationClient).provisionTenantSchema(tenantId, "mayo-clinic");
		verify(adminBootstrapClient).bootstrapTenant(tenantId, "mayo-clinic", null);
	}

	@Test
	void createTenant_forwardsSelectedColorPanelOptionsToAdminService() {
		TenantServiceImpl service = new TenantServiceImpl(
			tenantRepository,
			keycloakIdentityService,
			keycloakProperties,
			serviceClientProperties,
			adminMigrationClient,
			adminBootstrapClient,
			adminManagementService,
			transactionTemplate,
			new TenantMapper()
		);

		UUID tenantId = UUID.randomUUID();
		Instant now = Instant.now();
		when(tenantRepository.existsByTenantCodeIgnoreCase("moyo")).thenReturn(false);
		when(tenantRepository.existsByDomainIgnoreCase("moyo.com")).thenReturn(false);
		when(tenantRepository.saveAndFlush(any(Tenant.class))).thenAnswer(inv -> {
			Tenant t = inv.getArgument(0);
			t.setId(tenantId);
			t.setCreatedAt(now);
			t.setUpdatedAt(now);
			return t;
		});
		AdminBootstrapClient.BootstrapBrandingPayload expectedPayload =
			new AdminBootstrapClient.BootstrapBrandingPayload("EMERALD_HEALTH", "#0F766E", null, null, null, "Care for all");
		when(adminMigrationClient.provisionTenantSchema(tenantId, "moyo"))
			.thenReturn(new TenantSchemaProvisionResult("tenant_moyo", "SUCCESS", 5, null));
		when(adminBootstrapClient.bootstrapTenant(tenantId, "moyo", expectedPayload))
			.thenReturn(new TenantBootstrapResult(
				tenantId,
				"moyo",
				true,
				new TenantBootstrapResult.BrandingSummary("EMERALD_HEALTH", "#0F766E", "#14B8A6", "#F59E0B", java.util.Map.of("cssVariables", java.util.Map.of("--brand-primary", "#0F766E"))),
				List.of(
					new TenantBootstrapResult.PortalSummary("ADMIN", true, false, "Moyo Admin", "https://admin.moyo.com"),
					new TenantBootstrapResult.PortalSummary("PROVIDER", true, false, "Moyo Provider", "https://provider.moyo.com"),
					new TenantBootstrapResult.PortalSummary("PATIENT", true, true, "Moyo Patient", "https://patient.moyo.com")
				),
				null
			));

		TenantResponse response = service.createTenant(new CreateTenantRequest(
			"moyo", "Moyo Hospital", "moyo.com", "1234567890", "CA", "admin@moyo.com",
			"EMERALD_HEALTH", "#0F766E", null, null, null, "Care for all"
		));

		assertEquals("EMERALD_HEALTH", response.themePreset());
		assertEquals("#0F766E", response.primaryColor());
		assertEquals("#14B8A6", response.secondaryColor());
		verify(adminBootstrapClient).bootstrapTenant(tenantId, "moyo", expectedPayload);
	}

	@Test
	void createTenant_skipsSchemaProvisioningWhenDisabled() {
		ServiceClientProperties disabledProps = new ServiceClientProperties("", "", false, false);
		TenantServiceImpl service = new TenantServiceImpl(
			tenantRepository,
			keycloakIdentityService,
			keycloakProperties,
			disabledProps,
			adminMigrationClient,
			adminBootstrapClient,
			adminManagementService,
			transactionTemplate,
			new TenantMapper()
		);

		UUID tenantId = UUID.randomUUID();
		when(tenantRepository.existsByTenantCodeIgnoreCase("cleveland")).thenReturn(false);
		when(tenantRepository.existsByDomainIgnoreCase("cleveland.org")).thenReturn(false);
		when(tenantRepository.saveAndFlush(any(Tenant.class))).thenAnswer(inv -> {
			Tenant t = inv.getArgument(0);
			t.setId(tenantId);
			return t;
		});

		service.createTenant(new CreateTenantRequest(
			"cleveland", "Cleveland Clinic", "cleveland.org", "9876543210", "OH", "admin@cleveland.org"
		));

		verify(adminMigrationClient, never()).provisionTenantSchema(any(), any());
		verify(adminBootstrapClient, never()).bootstrapTenant(any(), any(), any());
	}

	@Test
	void updateTenant_updatesFieldsAndRejectsDuplicateDomain() {
		TenantServiceImpl service = new TenantServiceImpl(
			tenantRepository,
			keycloakIdentityService,
			keycloakProperties,
			serviceClientProperties,
			adminMigrationClient,
			adminBootstrapClient,
			adminManagementService,
			transactionTemplate,
			new TenantMapper()
		);

		UUID tenantId = UUID.randomUUID();
		Tenant existing = Tenant.builder()
			.id(tenantId)
			.tenantCode("mayo-clinic")
			.organizationName("Mayo Clinic")
			.domain("mayo.org")
			.npiNumber("1234567890")
			.stateCode("MN")
			.contactEmail("admin@mayo.org")
			.active(true)
			.build();

		when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(existing));
		when(tenantRepository.existsByDomainIgnoreCaseAndIdNot("mayoclinic.org", tenantId)).thenReturn(false);
		when(tenantRepository.save(any(Tenant.class))).thenAnswer(inv -> inv.getArgument(0));

		TenantResponse updated = service.updateTenant(tenantId, new UpdateTenantRequest(
			"Mayo Clinic Health", "MayoClinic.org", "1111222233", "FL", "Ops@MayoClinic.org"
		));

		assertEquals("Mayo Clinic Health", updated.organizationName());
		assertEquals("mayoclinic.org", updated.domain());
		assertEquals("ops@mayoclinic.org", updated.contactEmail());

		when(tenantRepository.existsByDomainIgnoreCaseAndIdNot("taken.org", tenantId)).thenReturn(true);
		assertThrows(DuplicateResourceException.class, () -> service.updateTenant(tenantId, new UpdateTenantRequest(
			"Mayo", "taken.org", "1111222233", "FL", "ops@taken.org"
		)));
	}
}

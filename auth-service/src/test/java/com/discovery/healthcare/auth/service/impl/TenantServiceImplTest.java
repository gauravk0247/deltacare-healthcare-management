package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.client.AdminMigrationClient;
import com.discovery.healthcare.auth.client.TenantSchemaProvisionResult;
import com.discovery.healthcare.auth.config.KeycloakProperties;
import com.discovery.healthcare.auth.config.ServiceClientProperties;
import com.discovery.healthcare.auth.dto.request.CreateTenantRequest;
import com.discovery.healthcare.auth.dto.response.TenantResponse;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.mapper.TenantMapper;
import com.discovery.healthcare.auth.repository.TenantRepository;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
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
	private TransactionTemplate transactionTemplate;

	private KeycloakProperties keycloakProperties;
	private ServiceClientProperties serviceClientProperties;

	@BeforeEach
	void setUp() {
		keycloakProperties = new KeycloakProperties(
			false, "http://localhost:8090", "deltacare", "client", "secret",
			"master", "admin-cli", "admin", "admin"
		);
		serviceClientProperties = new ServiceClientProperties(
			"http://admin-service", "http://partner-integration-service",
			true, false, 5000, 30000
		);
		when(transactionTemplate.execute(any())).thenAnswer(inv -> {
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

		TenantResponse response = service.createTenant(new CreateTenantRequest(
			"mayo-clinic", "Mayo Clinic", "mayo.org", "1234567890", "MN", "admin@mayo.org"
		));

		assertEquals(tenantId, response.id());
		assertEquals("mayo-clinic", response.tenantCode());
		assertEquals("tenant_mayo_clinic", response.schemaName());
		assertEquals("SUCCESS", response.schemaMigrationStatus());
		verify(adminMigrationClient).provisionTenantSchema(tenantId, "mayo-clinic");
	}

	@Test
	void createTenant_skipsSchemaProvisioningWhenDisabled() {
		ServiceClientProperties disabledProps = new ServiceClientProperties(
			"http://admin-service", "http://partner-integration-service",
			false, false, 5000, 30000
		);
		TenantServiceImpl service = new TenantServiceImpl(
			tenantRepository,
			keycloakIdentityService,
			keycloakProperties,
			disabledProps,
			adminMigrationClient,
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
	}
}

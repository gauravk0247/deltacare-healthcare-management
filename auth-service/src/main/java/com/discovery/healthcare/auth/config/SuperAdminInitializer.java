package com.discovery.healthcare.auth.config;

import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.UserAccount;
import com.discovery.healthcare.auth.repository.UserAccountRepository;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import com.discovery.healthcare.auth.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verifies the database-seeded singleton {@code SUPER_ADMIN} in the master {@code PLATFORM}
 * tenant on startup and links its Keycloak user ID when Keycloak integration is enabled.
 * Credentials are seeded in PostgreSQL (not in {@code application.yaml}).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SuperAdminInitializer implements ApplicationRunner {

	private final UserAccountRepository userAccountRepository;
	private final KeycloakIdentityService keycloakIdentityService;
	private final KeycloakProperties keycloakProperties;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		TenantContext.runInTenant(TenantContext.PLATFORM_TENANT_ID, () -> {
			UserAccount superAdmin = userAccountRepository.findFirstByRole(Role.SUPER_ADMIN).orElse(null);
			if (superAdmin == null) {
				log.warn(
					"No SUPER_ADMIN account found in master tenant '{}'. " +
						"Ensure the PostgreSQL init script or Liquibase seed changelog has been executed.",
					TenantContext.PLATFORM_TENANT_ID
				);
				return;
			}

			if (keycloakProperties.enabled()
				&& (superAdmin.getKeycloakUserId() == null || superAdmin.getKeycloakUserId().isBlank())) {
				try {
					keycloakIdentityService.findUserIdByUsername(superAdmin.getUsername())
						.ifPresentOrElse(
							existingId -> {
								keycloakIdentityService.ensureRealmRoleAssigned(existingId, Role.SUPER_ADMIN);
								superAdmin.setKeycloakUserId(existingId);
								userAccountRepository.save(superAdmin);
								log.info(
									"Linked DB SUPER_ADMIN account '{}' to Keycloak user ID '{}'",
									superAdmin.getUsername(), existingId
								);
							},
							() -> log.warn(
								"DB SUPER_ADMIN account '{}' is not yet linked to a Keycloak user in realm '{}'. " +
									"Create the user in Keycloak or import the realm configuration to enable OIDC login.",
								superAdmin.getUsername(), keycloakProperties.realm()
							)
						);
				} catch (RuntimeException ex) {
					log.warn(
						"Could not verify Keycloak link for SUPER_ADMIN '{}': {}",
						superAdmin.getUsername(), ex.getMessage()
					);
				}
			}

			log.info(
				"Verified singleton SUPER_ADMIN account '{}' in master tenant '{}'",
				superAdmin.getUsername(), TenantContext.PLATFORM_TENANT_ID
			);
		});
	}
}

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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ensures the single platform SUPER_ADMIN exists in both PostgreSQL ({@code PLATFORM} tenant)
 * and Keycloak on startup.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SuperAdminInitializer implements ApplicationRunner {

	private final UserAccountRepository userAccountRepository;
	private final KeycloakIdentityService keycloakIdentityService;
	private final KeycloakProperties keycloakProperties;
	private final SuperAdminProperties superAdminProperties;
	private final PasswordEncoder passwordEncoder;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		TenantContext.runInTenant(TenantContext.PLATFORM_TENANT_ID, () -> {
			if (userAccountRepository.existsByRole(Role.SUPER_ADMIN)) {
				log.info("Singleton SUPER_ADMIN already initialized");
				return;
			}

			String username = superAdminProperties.username().trim();
			String email = superAdminProperties.email().trim().toLowerCase();
			String keycloakUserId = null;

			if (keycloakProperties.enabled()) {
				keycloakUserId = keycloakIdentityService.findUserIdByUsername(username)
					.map(existingId -> {
						keycloakIdentityService.ensureRealmRoleAssigned(existingId, Role.SUPER_ADMIN);
						return existingId;
					})
					.orElseGet(() -> keycloakIdentityService.createUser(
						TenantContext.PLATFORM_TENANT_ID,
						null,
						username,
						email,
						superAdminProperties.fullName(),
						superAdminProperties.password(),
						Role.SUPER_ADMIN
					));
			}

			UserAccount superAdmin = UserAccount.builder()
				.tenantId(TenantContext.PLATFORM_TENANT_ID)
				.keycloakUserId(keycloakUserId)
				.username(username)
				.email(email)
				.passwordHash(passwordEncoder.encode(superAdminProperties.password()))
				.fullName(superAdminProperties.fullName())
				.role(Role.SUPER_ADMIN)
				.enabled(true)
				.build();

			userAccountRepository.save(superAdmin);
			log.info("Initialized singleton SUPER_ADMIN account '{}'", username);
		});
	}
}

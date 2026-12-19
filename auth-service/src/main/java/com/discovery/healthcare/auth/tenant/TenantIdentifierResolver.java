package com.discovery.healthcare.auth.tenant;

import org.hibernate.cfg.AvailableSettings;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Integrates {@link TenantContext} with Hibernate's discriminator-based {@code @TenantId} multi-tenancy
 * so all tenant-scoped PostgreSQL queries and inserts automatically isolate by {@code tenant_id}.
 */
@Component
public class TenantIdentifierResolver
	implements CurrentTenantIdentifierResolver<String>, HibernatePropertiesCustomizer {

	@Override
	public String resolveCurrentTenantIdentifier() {
		return TenantContext.getTenantId();
	}

	@Override
	public boolean validateExistingCurrentSessions() {
		return true;
	}

	@Override
	public void customize(Map<String, Object> hibernateProperties) {
		hibernateProperties.put(AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, this);
	}
}

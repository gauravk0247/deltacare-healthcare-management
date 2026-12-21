package com.discovery.healthcare.auth.tenant;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Executes callbacks inside a fresh transaction whose Hibernate {@code @TenantId} session
 * is bound to the specified {@code tenantId}.
 * <p>
 * Hibernate resolves {@code CurrentTenantIdentifierResolver} once when a session opens.
 * Using {@code PROPAGATION_REQUIRES_NEW} after updating {@link TenantContext} guarantees
 * cross-tenant operations never silently execute against an outer transaction's tenant.
 */
@Component
public class TenantTransactionExecutor {

	private final TransactionTemplate readOnlyTemplate;
	private final TransactionTemplate readWriteTemplate;

	public TenantTransactionExecutor(PlatformTransactionManager transactionManager) {
		this.readOnlyTemplate = new TransactionTemplate(transactionManager);
		this.readOnlyTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		this.readOnlyTemplate.setReadOnly(true);

		this.readWriteTemplate = new TransactionTemplate(transactionManager);
		this.readWriteTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		this.readWriteTemplate.setReadOnly(false);
	}

	public <T> T read(String tenantId, Supplier<T> action) {
		return TenantContext.executeInTenant(tenantId, () -> readOnlyTemplate.execute(status -> action.get()));
	}

	public <T> T write(String tenantId, Supplier<T> action) {
		return TenantContext.executeInTenant(tenantId, () -> readWriteTemplate.execute(status -> action.get()));
	}

	public void writeVoid(String tenantId, Runnable action) {
		write(tenantId, () -> {
			action.run();
			return null;
		});
	}
}

package com.discovery.healthcare.auth.repository;

import com.discovery.healthcare.auth.entity.PasswordActionToken;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Cross-tenant lookup helper for unauthenticated token-link requests
 * ({@code validate}, {@code set-password}, {@code reset-password}) where the caller
 * may not pass {@code X-Tenant-ID}. Normal writes stay inside {@code TenantTransactionExecutor}.
 */
@Component
public class PasswordActionTokenQueryRepository {

	@PersistenceContext
	private EntityManager entityManager;

	@SuppressWarnings("unchecked")
	public Optional<PasswordActionToken> findByTokenHashCrossTenant(String tokenHash) {
		Query query = entityManager.createNativeQuery(
			"SELECT * FROM password_action_tokens WHERE token_hash = :tokenHash",
			PasswordActionToken.class
		);
		query.setParameter("tokenHash", tokenHash);
		List<PasswordActionToken> results = query.getResultList();
		return results.isEmpty() ? Optional.empty() : Optional.of(results.getFirst());
	}
}

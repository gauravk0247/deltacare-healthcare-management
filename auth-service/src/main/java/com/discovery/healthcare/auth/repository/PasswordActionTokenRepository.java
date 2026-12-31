package com.discovery.healthcare.auth.repository;

import com.discovery.healthcare.auth.entity.PasswordActionToken;
import com.discovery.healthcare.auth.entity.PasswordActionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Tenant-isolated repository for managing {@link PasswordActionToken} records.
 */
public interface PasswordActionTokenRepository extends JpaRepository<PasswordActionToken, UUID> {

	Optional<PasswordActionToken> findByTokenHash(String tokenHash);

	@Modifying
	@Query("""
		UPDATE PasswordActionToken t
		SET t.usedAt = :now
		WHERE t.userId = :userId
		  AND t.actionType = :actionType
		  AND t.usedAt IS NULL
		""")
	int invalidateOpenTokensByUserAndType(
		@Param("userId") UUID userId,
		@Param("actionType") PasswordActionType actionType,
		@Param("now") Instant now
	);

	@Modifying
	@Query("""
		UPDATE PasswordActionToken t
		SET t.usedAt = :now
		WHERE t.userId = :userId
		  AND t.usedAt IS NULL
		""")
	int invalidateAllOpenTokensByUser(
		@Param("userId") UUID userId,
		@Param("now") Instant now
	);
}

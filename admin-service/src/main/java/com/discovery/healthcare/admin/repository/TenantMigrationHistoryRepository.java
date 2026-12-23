package com.discovery.healthcare.admin.repository;

import com.discovery.healthcare.admin.entity.MigrationStatus;
import com.discovery.healthcare.admin.entity.TenantMigrationHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantMigrationHistoryRepository extends JpaRepository<TenantMigrationHistory, UUID> {

	Page<TenantMigrationHistory> findAllByOrderByExecutedAtDesc(Pageable pageable);

	Page<TenantMigrationHistory> findAllByTenantIdOrderByExecutedAtDesc(UUID tenantId, Pageable pageable);

	Page<TenantMigrationHistory> findAllByStatusOrderByExecutedAtDesc(MigrationStatus status, Pageable pageable);

	Page<TenantMigrationHistory> findAllByTenantIdAndStatusOrderByExecutedAtDesc(
		UUID tenantId,
		MigrationStatus status,
		Pageable pageable
	);

	Optional<TenantMigrationHistory> findFirstByTenantIdOrderByExecutedAtDesc(UUID tenantId);

	long countByStatus(MigrationStatus status);

	@Query("""
		SELECT h FROM TenantMigrationHistory h
		WHERE h.tenantId IN :tenantIds
		  AND h.executedAt = (
		      SELECT MAX(h2.executedAt) FROM TenantMigrationHistory h2
		      WHERE h2.tenantId = h.tenantId
		  )
		""")
	List<TenantMigrationHistory> findLatestByTenantIds(@Param("tenantIds") Collection<UUID> tenantIds);
}

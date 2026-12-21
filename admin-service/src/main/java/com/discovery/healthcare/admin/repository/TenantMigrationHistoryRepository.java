package com.discovery.healthcare.admin.repository;

import com.discovery.healthcare.admin.entity.MigrationStatus;
import com.discovery.healthcare.admin.entity.TenantMigrationHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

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
}

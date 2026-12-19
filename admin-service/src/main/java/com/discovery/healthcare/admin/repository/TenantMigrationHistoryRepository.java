package com.discovery.healthcare.admin.repository;

import com.discovery.healthcare.admin.entity.TenantMigrationHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TenantMigrationHistoryRepository extends JpaRepository<TenantMigrationHistory, UUID> {
}

package com.discovery.healthcare.admin.repository;

import com.discovery.healthcare.admin.entity.TenantRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TenantRecordRepository extends JpaRepository<TenantRecord, UUID> {

	List<TenantRecord> findAllByActiveTrueOrderByCreatedAtAsc();

	List<TenantRecord> findAllByOrderByCreatedAtAsc();
}

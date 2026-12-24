package com.discovery.healthcare.auth.repository;

import com.discovery.healthcare.auth.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for managing US healthcare provider {@link Tenant} records.
 */
public interface TenantRepository extends JpaRepository<Tenant, UUID> {

	Optional<Tenant> findByTenantCodeIgnoreCase(String tenantCode);

	Optional<Tenant> findByDomainIgnoreCase(String domain);

	boolean existsByTenantCodeIgnoreCase(String tenantCode);

	boolean existsByDomainIgnoreCase(String domain);

	boolean existsByDomainIgnoreCaseAndIdNot(String domain, UUID id);

	List<Tenant> findAllByOrderByCreatedAtDesc();
}

package com.discovery.healthcare.admin.mapper;

import com.discovery.healthcare.admin.dto.response.MigrationHistoryResponse;
import com.discovery.healthcare.admin.entity.TenantMigrationHistory;
import org.springframework.stereotype.Component;

/**
 * Standard mapper translating {@link TenantMigrationHistory} entities to DTOs.
 */
@Component
public class MigrationHistoryMapper {

	public MigrationHistoryResponse toDto(TenantMigrationHistory entity) {
		return MigrationHistoryResponse.from(entity);
	}
}

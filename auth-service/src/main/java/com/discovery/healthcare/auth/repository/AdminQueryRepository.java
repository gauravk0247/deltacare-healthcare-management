package com.discovery.healthcare.auth.repository;

import com.discovery.healthcare.auth.dto.response.PageResponse;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.UserAccount;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Parameterized native-SQL repository helper for {@code SUPER_ADMIN} cross-tenant queries
 * and paginated admin searches. Normal tenant-scoped operations continue to use
 * {@link UserAccountRepository} so Hibernate's {@code @TenantId} isolation stays enforced.
 */
@Component
public class AdminQueryRepository {

	private static final Map<String, String> SORT_COLUMNS = Map.of(
		"createdat", "created_at",
		"updatedat", "updated_at",
		"username", "username",
		"email", "email",
		"fullname", "full_name",
		"enabled", "enabled",
		"deleted", "deleted",
		"deletedat", "deleted_at",
		"tenantid", "tenant_id"
	);

	@PersistenceContext
	private EntityManager entityManager;

	public PageResponse<UserAccount> searchUsers(
		String tenantId,
		Collection<Role> roles,
		Boolean enabled,
		String search,
		int page,
		int size,
		String sortBy,
		String sortDir
	) {
		return searchUsers(tenantId, roles, enabled, search, false, page, size, sortBy, sortDir);
	}

	@SuppressWarnings("unchecked")
	public PageResponse<UserAccount> searchUsers(
		String tenantId,
		Collection<Role> roles,
		Boolean enabled,
		String search,
		boolean includeDeleted,
		int page,
		int size,
		String sortBy,
		String sortDir
	) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);

		StringBuilder where = new StringBuilder(" WHERE 1=1 ");
		Map<String, Object> params = new LinkedHashMap<>();

		if (!includeDeleted) {
			where.append(" AND deleted = false ");
		}

		if (tenantId != null && !tenantId.isBlank()) {
			where.append(" AND LOWER(tenant_id) = LOWER(:tenantId) ");
			params.put("tenantId", tenantId.trim());
		}

		if (roles != null && !roles.isEmpty()) {
			where.append(" AND role IN (:roles) ");
			params.put("roles", roles.stream().map(Enum::name).toList());
		}

		if (enabled != null) {
			where.append(" AND enabled = :enabled ");
			params.put("enabled", enabled);
		}

		if (search != null && !search.isBlank()) {
			where.append(" AND (LOWER(username) LIKE :pattern OR LOWER(email) LIKE :pattern OR LOWER(full_name) LIKE :pattern) ");
			params.put("pattern", "%" + search.trim().toLowerCase(Locale.ROOT) + "%");
		}

		String countSql = "SELECT COUNT(*) FROM auth_users" + where;
		Query countQuery = entityManager.createNativeQuery(countSql);
		params.forEach(countQuery::setParameter);
		long totalElements = ((Number) countQuery.getSingleResult()).longValue();

		if (totalElements == 0) {
			return PageResponse.of(List.of(), safePage, safeSize, 0);
		}

		String orderColumn = resolveSortColumn(sortBy);
		String orderDirection = "asc".equalsIgnoreCase(sortDir) ? "ASC" : "DESC";

		String dataSql = "SELECT * FROM auth_users" + where + " ORDER BY " + orderColumn + " " + orderDirection;
		Query dataQuery = entityManager.createNativeQuery(dataSql, UserAccount.class);
		params.forEach(dataQuery::setParameter);
		dataQuery.setFirstResult(safePage * safeSize);
		dataQuery.setMaxResults(safeSize);

		List<UserAccount> content = dataQuery.getResultList();
		return PageResponse.of(content, safePage, safeSize, totalElements);
	}

	@SuppressWarnings("unchecked")
	public Optional<UserAccount> findByIdCrossTenant(UUID id) {
		Query query = entityManager.createNativeQuery(
			"SELECT * FROM auth_users WHERE id = :id AND deleted = false",
			UserAccount.class
		);
		query.setParameter("id", id);
		List<UserAccount> results = query.getResultList();
		return results.isEmpty() ? Optional.empty() : Optional.of(results.getFirst());
	}

	private String resolveSortColumn(String sortBy) {
		if (sortBy == null || sortBy.isBlank()) {
			return "created_at";
		}
		String key = sortBy.trim().toLowerCase(Locale.ROOT).replace("_", "");
		String column = SORT_COLUMNS.get(key);
		if (column == null) {
			throw new IllegalArgumentException(
				"Invalid sortBy field '" + sortBy + "'. Allowed values: createdAt, updatedAt, username, email, fullName, enabled, deleted, deletedAt, tenantId"
			);
		}
		return column;
	}
}

package com.discovery.healthcare.auth.client;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Outcome returned by {@code admin-service} when provisioning a tenant's PostgreSQL schema.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TenantSchemaProvisionResult(
	String targetSchema,
	String status,
	int appliedChangesets,
	String errorMessage
) {
}

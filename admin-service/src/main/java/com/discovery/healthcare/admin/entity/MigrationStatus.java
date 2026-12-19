package com.discovery.healthcare.admin.entity;

/**
 * Outcome status of a Liquibase migration execution.
 */
public enum MigrationStatus {
	SUCCESS,
	UP_TO_DATE,
	FAILED,
	SKIPPED
}

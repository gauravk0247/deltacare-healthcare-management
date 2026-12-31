package com.discovery.healthcare.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.TenantId;

import java.time.Instant;
import java.util.UUID;

/**
 * Multi-tenant authentication user record stored in PostgreSQL and linked to Keycloak.
 * Isolated per {@code tenant_id} via Hibernate's {@link TenantId} discriminator.
 */
@Entity
@Table(
	name = "auth_users",
	uniqueConstraints = {
		@UniqueConstraint(name = "uk_auth_users_tenant_username", columnNames = {"tenant_id", "username"}),
		@UniqueConstraint(name = "uk_auth_users_tenant_email", columnNames = {"tenant_id", "email"})
	},
	indexes = {
		@Index(name = "idx_auth_users_tenant", columnList = "tenant_id"),
		@Index(name = "idx_auth_users_username", columnList = "username"),
		@Index(name = "idx_auth_users_email", columnList = "email"),
		@Index(name = "idx_auth_users_role", columnList = "role"),
		@Index(name = "idx_auth_users_deleted", columnList = "deleted")
	}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAccount {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@TenantId
	@Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
	private String tenantId;

	@Column(name = "keycloak_user_id", length = 64)
	private String keycloakUserId;

	@Column(nullable = false, length = 100)
	private String username;

	@Column(nullable = false, length = 150)
	private String email;

	@Column(name = "password_hash", nullable = false)
	private String passwordHash;

	@Column(name = "full_name", nullable = false, length = 150)
	private String fullName;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private Role role;

	@Column(nullable = false)
	@Builder.Default
	private boolean enabled = true;

	@Column(name = "password_set", nullable = false)
	@Builder.Default
	private boolean passwordSet = true;

	@Column(name = "email_verified", nullable = false)
	@Builder.Default
	private boolean emailVerified = true;

	@Column(name = "invite_sent_at")
	private Instant inviteSentAt;

	@Column(name = "password_changed_at")
	private Instant passwordChangedAt;

	@Column(nullable = false)
	@Builder.Default
	private boolean deleted = false;

	@Column(name = "deleted_at")
	private Instant deletedAt;

	@Column(name = "created_by")
	private UUID createdBy;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}
}

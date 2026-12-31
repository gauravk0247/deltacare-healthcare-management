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
 * Single-use SHA-256 hashed token for account onboarding invitations ({@link PasswordActionType#SET_PASSWORD})
 * and forgot-password resets ({@link PasswordActionType#RESET_PASSWORD}).
 */
@Entity
@Table(
	name = "password_action_tokens",
	uniqueConstraints = {
		@UniqueConstraint(name = "uk_password_action_tokens_hash", columnNames = {"token_hash"})
	},
	indexes = {
		@Index(name = "idx_password_action_tokens_tenant", columnList = "tenant_id"),
		@Index(name = "idx_password_action_tokens_user_id", columnList = "user_id"),
		@Index(name = "idx_password_action_tokens_expires_at", columnList = "expires_at")
	}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PasswordActionToken {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@TenantId
	@Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
	private String tenantId;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "token_hash", nullable = false, length = 64, unique = true)
	private String tokenHash;

	@Enumerated(EnumType.STRING)
	@Column(name = "action_type", nullable = false, length = 30)
	private PasswordActionType actionType;

	@Enumerated(EnumType.STRING)
	@Column(name = "portal_type", nullable = false, length = 20)
	private PortalType portalType;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(name = "used_at")
	private Instant usedAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void onCreate() {
		if (this.createdAt == null) {
			this.createdAt = Instant.now();
		}
	}

	public boolean isUsed() {
		return usedAt != null;
	}

	public boolean isExpired(Instant now) {
		return expiresAt != null && !expiresAt.isAfter(now);
	}
}

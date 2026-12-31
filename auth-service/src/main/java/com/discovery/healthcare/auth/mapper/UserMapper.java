package com.discovery.healthcare.auth.mapper;

import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.entity.UserAccount;
import org.springframework.stereotype.Component;

/**
 * Maps persistence entities to API response DTOs.
 */
@Component
public class UserMapper {

	public UserResponse toResponse(UserAccount account) {
		return new UserResponse(
			account.getId(),
			account.getTenantId(),
			account.getKeycloakUserId(),
			account.getUsername(),
			account.getEmail(),
			account.getFullName(),
			account.getRole(),
			account.isEnabled(),
			account.isPasswordSet(),
			account.isEmailVerified(),
			account.getInviteSentAt(),
			account.getPasswordChangedAt(),
			account.isDeleted(),
			account.getDeletedAt(),
			account.getCreatedBy(),
			account.getCreatedAt(),
			account.getUpdatedAt()
		);
	}
}

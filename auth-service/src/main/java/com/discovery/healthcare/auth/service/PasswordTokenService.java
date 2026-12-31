package com.discovery.healthcare.auth.service;

import com.discovery.healthcare.auth.entity.PasswordActionType;
import com.discovery.healthcare.auth.entity.PortalType;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.UserAccount;

import java.time.Instant;

/**
 * Manages single-use invite/reset tokens, portal link construction, and outbound email dispatch.
 */
public interface PasswordTokenService {

	record IssuedToken(String rawToken, Instant expiresAt, PortalType portalType, String actionUrl) {
	}

	/** Creates a hashed single-use token, invalidating prior open tokens of the same type for the user. */
	IssuedToken issueToken(UserAccount user, PasswordActionType actionType, PortalType portalType);

	/** Generates a {@code SET_PASSWORD} token and sends the branded onboarding email. */
	boolean sendSetPasswordInvite(UserAccount user);

	/** Generates a {@code RESET_PASSWORD} token and sends the branded password reset email. */
	boolean sendPasswordReset(UserAccount user, PortalType requestedPortal);

	/** Sends a password-updated confirmation email with a portal login link. */
	boolean sendPasswordChangedConfirmation(UserAccount user, PortalType portalType);

	/** Resolves the default portal type corresponding to a user's role. */
	PortalType resolvePortalForRole(Role role);

	/** Resolves the base URL of a tenant's portal (branding URL or configured local fallback). */
	String resolvePortalBaseUrl(String tenantCode, PortalType portalType);
}

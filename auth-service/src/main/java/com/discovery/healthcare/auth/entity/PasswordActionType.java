package com.discovery.healthcare.auth.entity;

/**
 * Supported single-use email token actions.
 */
public enum PasswordActionType {
	/** Onboarding invitation allowing a new user to set their initial password. */
	SET_PASSWORD,
	/** Self-service forgot-password reset flow. */
	RESET_PASSWORD
}

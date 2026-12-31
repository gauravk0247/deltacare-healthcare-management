package com.discovery.healthcare.auth.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Cryptographic helpers for generating URL-safe action tokens, SHA-256 token hashes,
 * and strong unguessable temporary passwords for invited accounts.
 */
public final class PasswordGenerator {

	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
	private static final String LOWER = "abcdefghijkmnpqrstuvwxyz";
	private static final String DIGITS = "23456789";
	private static final String SPECIAL = "!@#$%^&*_-+=";
	private static final String ALL = UPPER + LOWER + DIGITS + SPECIAL;

	private PasswordGenerator() {
	}

	/** Generates a 256-bit URL-safe raw token for invite/reset links. */
	public static String generateActionToken() {
		byte[] bytes = new byte[32];
		SECURE_RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	/** Returns the lowercase SHA-256 hex digest of a raw token. */
	public static String sha256Hex(String rawToken) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
		}
	}

	/**
	 * Generates a strong 24-character random placeholder password so invited users
	 * cannot sign in until they set their own password via email link.
	 */
	public static String generatePlaceholderPassword() {
		char[] chars = new char[24];
		chars[0] = UPPER.charAt(SECURE_RANDOM.nextInt(UPPER.length()));
		chars[1] = LOWER.charAt(SECURE_RANDOM.nextInt(LOWER.length()));
		chars[2] = DIGITS.charAt(SECURE_RANDOM.nextInt(DIGITS.length()));
		chars[3] = SPECIAL.charAt(SECURE_RANDOM.nextInt(SPECIAL.length()));
		for (int i = 4; i < chars.length; i++) {
			chars[i] = ALL.charAt(SECURE_RANDOM.nextInt(ALL.length()));
		}
		// Fisher-Yates shuffle
		for (int i = chars.length - 1; i > 0; i--) {
			int j = SECURE_RANDOM.nextInt(i + 1);
			char tmp = chars[i];
			chars[i] = chars[j];
			chars[j] = tmp;
		}
		return new String(chars);
	}

	/** Masks an email address for unauthenticated token validation views (e.g. {@code j***@example.com}). */
	public static String maskEmail(String email) {
		if (email == null || !email.contains("@")) {
			return "***";
		}
		int atIdx = email.indexOf('@');
		String local = email.substring(0, atIdx);
		String domain = email.substring(atIdx);
		if (local.length() <= 1) {
			return local + "***" + domain;
		}
		return local.charAt(0) + "***" + domain;
	}
}

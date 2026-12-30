package com.geekive.goviz.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PasswordTest {
	@Test
	void passwordsUseIndependentSaltsAndMatchOnlyTheOriginal() {
		var encoder = new SecurityConfig().passwordEncoder();
		String password = "local test password";
		String hash = encoder.encode(password);
		assertNotEquals(password, hash);
		assertNotEquals(hash, encoder.encode(password));
		assertTrue(encoder.matches(password, hash));
		assertFalse(encoder.matches(password + "!", hash));
	}
}

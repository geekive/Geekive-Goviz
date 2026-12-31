package com.geekive.goviz.auth;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class VerificationTest {
	private static final String EMAIL = "test@example.invalid";
	private static final String PASSWORD = "local test value";

	private static class Inbox extends CodeMailer {
		String code;
		Inbox() { super(null); }
		@Override
		void send(String email, String action, String value) { code = value; }
	}

	private static class Accounts extends AccountStore {
		long revision;
		Accounts() { super(null, null); }
		@Override
		public long version(String email) { return revision; }
		@Override
		void save(String email, String password, long version, String name) {
			assertEquals(revision, version);
			revision++;
		}
	}

	private final Accounts accounts = new Accounts();
	private final Inbox inbox = new Inbox();
	private final Verification verification = new Verification(accounts, inbox);

	@Test
	void codeIsBoundToAddressAndPurposeAndUsedOnlyOnce() throws Exception {
		verification.send(EMAIL, true);
		assertNull(verification.verify("other@example.invalid", true, inbox.code));
		assertNull(verification.verify(EMAIL, false, inbox.code));
		var grant = verification.verify(EMAIL, true, inbox.code);
		assertTrue(grant.valid(EMAIL, true));
		assertFalse(grant.valid(EMAIL, false));
		assertNull(verification.verify(EMAIL, true, inbox.code));
		assertEquals(0, accounts.revision);
		verification.finish(grant, PASSWORD, "test");
		assertEquals(1, accounts.revision);
	}

	@Test
	void fifthWrongGuessDisablesTheCode() throws Exception {
		verification.send(EMAIL, true);
		String wrong = inbox.code.equals("00000000") ? "11111111" : "00000000";
		for (int i = 0; i < 5; i++) assertNull(verification.verify(EMAIL, true, wrong));
		assertNull(verification.verify(EMAIL, true, inbox.code));
	}

	@Test
	void resetCannotCreateAnAccount() throws Exception {
		verification.send(EMAIL, false);
		assertThrows(IllegalArgumentException.class, () -> verification.verify(EMAIL, false, inbox.code));
		assertEquals(0, accounts.revision);
	}

	@Test
	void onlyVerifiedSessionCanFinish() {
		var controller = new AccountController(verification, new org.springframework.session.web.http.CookieHttpSessionIdResolver());
		for (String path : new String[]{"/signup", "/reset"}) {
			var request = new org.springframework.mock.web.MockHttpServletRequest();
			request.setServletPath(path);
			var model = new org.springframework.ui.ExtendedModelMap();
			controller.submit(request, model, EMAIL, "", "", "", "", "send");
			controller.submit(request, model, EMAIL, "", "", "", "", "resend");
			assertNotEquals(true, model.get("verified"));
			controller.submit(request, model, EMAIL, inbox.code, "", "", "", "verify");
			assertEquals(true, model.get("verified"));
			var other = new org.springframework.mock.web.MockHttpServletRequest();
			other.setServletPath(path);
			assertEquals("account", controller.submit(other, new org.springframework.ui.ExtendedModelMap(),
					EMAIL, "", PASSWORD, PASSWORD, "test", "finish"));
			assertEquals("account", controller.submit(request, model, EMAIL, "", PASSWORD, "", "test", "finish"));
			assertTrue(controller.submit(request, model, EMAIL, "", PASSWORD, PASSWORD, "test", "finish")
					.startsWith("redirect:/login"));
		}
		assertEquals(2, accounts.revision);
	}
}

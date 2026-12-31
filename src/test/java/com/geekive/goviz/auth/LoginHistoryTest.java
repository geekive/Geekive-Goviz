package com.geekive.goviz.auth;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.springframework.session.web.http.HttpSessionIdResolver;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.beans.factory.annotation.Autowired;

@SpringBootTest
class LoginHistoryTest {
	@Autowired AccountController accounts;
	@Autowired HttpSessionIdResolver sessions;
	@Autowired JdbcIndexedSessionRepository repository;

	@Test
	void firstPageSetsSessionCookieBeforeJspForward() {
		assertNotNull(repository);
		for (String path : List.of("/login", "/signup", "/reset")) {
			var request = new MockHttpServletRequest();
			request.setSecure(true);
			request.setServletPath(path);
			var response = new MockHttpServletResponse();
			accounts.page(request, response, null, new ExtendedModelMap());
			var header = response.getHeader("Set-Cookie");
			assertNotNull(header);
			assertTrue(header.startsWith("GOVIZ_SESSION="));
			assertTrue(header.contains("HttpOnly") && header.contains("SameSite=Lax") && header.contains("Secure"));
			request.setCookies(response.getCookies());
			assertEquals(List.of(request.getSession().getId()), sessions.resolveSessionIds(request));
		}
	}

	@Test
	void recordsOnlyBrowserAndDeviceFamily() {
		assertEquals("Edge · Windows", LoginHistory.client("Windows NT Chrome/140 Safari/537 Edg/140"));
		assertEquals("Safari · iOS", LoginHistory.client("iPhone Safari/600"));
		assertEquals("알 수 없음", LoginHistory.client(null));
	}
}

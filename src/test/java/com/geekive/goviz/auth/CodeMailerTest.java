package com.geekive.goviz.auth;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

class CodeMailerTest {
	@Test
	void verificationMailsIncludePlainTextHtmlAndLogo() throws Exception {
		for (String action : new String[]{"회원가입", "비밀번호 재설정"}) {
			var session = Session.getInstance(new Properties());
			var message = new MimeMessage(session);
			CodeMailer.verification(action, "01234567").applyTo(message);
			var bytes = new ByteArrayOutputStream();
			message.writeTo(bytes);
			var received = new MimeMessage(session, new ByteArrayInputStream(bytes.toByteArray()));
			assertEquals("[Goviz] " + action + " 인증번호", received.getSubject());
			assertTrue(received.isMimeType("multipart/alternative"));
			var parts = (Multipart) received.getContent();
			assertTrue(parts.getBodyPart(0).getContent().toString().contains("01234567"));
			var related = (Multipart) parts.getBodyPart(1).getContent();
			var html = related.getBodyPart(0).getContent().toString();
			var logo = related.getBodyPart(1);
			assertTrue(html.contains(action + " 인증번호"));
			assertTrue(html.contains("01234567"));
			assertTrue(html.contains("5분"));
			assertTrue(logo.isMimeType("image/png"));
			assertTrue(html.contains("cid:" + logo.getHeader("Content-ID")[0].replaceAll("[<>]", "")));
			assertTrue(logo.getInputStream().readAllBytes().length > 100);
		}
	}
}

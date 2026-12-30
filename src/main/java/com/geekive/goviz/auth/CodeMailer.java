package com.geekive.goviz.auth;

import org.springframework.stereotype.Component;
import com.geekive.goviz.mail.GovizMail;
import com.geekive.goviz.mail.GovizMailer;
import jakarta.mail.MessagingException;

@Component
public class CodeMailer {
	private final GovizMailer mailer;

	public CodeMailer(GovizMailer mailer) {
		this.mailer = mailer;
	}

	static GovizMail verification(String action, String code) {
		return new GovizMail(action + " 인증번호", code, "발급 후 5분간 유효",
				"인증번호는 누구에게도 알려주지 마세요.\n직접 요청하지 않았다면 이 메일을 무시하세요.");
	}

	void send(String email, String action, String code) throws MessagingException {
		mailer.send(email, verification(action, code));
	}
}

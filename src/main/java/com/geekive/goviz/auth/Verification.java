package com.geekive.goviz.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import jakarta.mail.MessagingException;
import org.springframework.stereotype.Service;

@Service
public class Verification {
	private record Challenge(byte[] digest, long expires, int attempts, long version) {}
	private final SecureRandom random = new SecureRandom();
	private final byte[] secret = new byte[32];
	private final Map<String, Challenge> pending = new HashMap<>();
	private final AccountStore accounts;
	private final CodeMailer mail;
	record Grant(String email, boolean signup, long version, long expires) implements java.io.Serializable {
		boolean valid(String address, boolean registering) {
			return email.equals(address) && signup == registering && System.currentTimeMillis() < expires;
		}
	}

	public Verification(AccountStore accounts, CodeMailer mail) {
		this.accounts = accounts;
		this.mail = mail;
		random.nextBytes(secret);
	}

	private byte[] digest(String key, String code) {
		try {
			var mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secret, "HmacSHA256"));
			return mac.doFinal((key + ":" + code).getBytes(StandardCharsets.UTF_8));
		} catch (java.security.GeneralSecurityException e) {
			throw new IllegalStateException(e);
		}
	}

	void send(String email, boolean signup) throws MessagingException {
		long version = accounts.version(email);
		String key = signup + ":" + email;
		String code = String.format(Locale.ROOT, "%08d", random.nextInt(100_000_000));
		long now = System.currentTimeMillis();
		var challenge = new Challenge(digest(key, code), now + 300_000, 5, version);
		synchronized (pending) {
			pending.values().removeIf(c -> c.expires <= now);
			pending.put(key, challenge);
		}
		try {
			// 가입 여부는 브라우저 응답에 노출하지 않는다.
			mail.send(email, signup ? "회원가입" : "비밀번호 재설정", code);
		} catch (MessagingException e) {
			synchronized (pending) { pending.remove(key, challenge); }
			throw e;
		}
	}

	// 인증번호는 목적과 이메일에 귀속되며 성공 시 한 번만 소비된다.
	Grant verify(String email, boolean signup, String code) {
		String key = signup + ":" + email;
		Challenge challenge;
		synchronized (pending) {
			challenge = pending.remove(key);
			if (challenge == null || challenge.expires <= System.currentTimeMillis()) return null;
			if (!MessageDigest.isEqual(challenge.digest, digest(key, code))) {
				if (challenge.attempts > 1)
					pending.put(key, new Challenge(challenge.digest, challenge.expires, challenge.attempts - 1, challenge.version));
				return null;
			}
		}
		if (signup != (challenge.version == 0))
			throw new IllegalArgumentException(signup ? "이미 신청한 이메일입니다. 승인 여부를 확인해 주세요." : "가입된 계정이 없습니다. 회원가입을 진행해 주세요.");
		return new Grant(email, signup, challenge.version, System.currentTimeMillis() + 600_000);
	}

	void finish(Grant grant, String password, String name) {
		accounts.save(grant.email, password, grant.version, name);
	}
}

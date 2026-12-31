package com.geekive.goviz.auth;

import java.util.Locale;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.geekive.goviz.common.Util;

@Service
public class AccountStore implements UserDetailsService {
	private final JdbcTemplate db;
	private final PasswordEncoder encoder;

	public AccountStore(JdbcTemplate db, PasswordEncoder encoder) {
		this.db = db;
		this.encoder = encoder;
	}

	public static String normalize(String email) {
		return email.strip().toLowerCase(Locale.ROOT);
	}

	@Override
	public UserDetails loadUserByUsername(String email) {
		return db.query("SELECT EMAIL, PASSWORD_HASH, AUTH_VERSION FROM `USER` WHERE EMAIL=? AND MEMBER_STATUS='ACTIVE'",
				(rs, row) -> User.withUsername(rs.getString(1)).password(rs.getString(2))
						.authorities("USER", "VERSION_" + rs.getLong(3)).build(), normalize(email))
				.stream().findFirst().orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
	}

	public long version(String email) {
		return db.queryForObject("SELECT COALESCE(MAX(AUTH_VERSION),0) FROM `USER` WHERE EMAIL=?", Long.class, email);
	}

	public long activeVersion(String email) {
		return db.queryForObject("SELECT COALESCE(MAX(AUTH_VERSION),0) FROM `USER` WHERE EMAIL=? AND MEMBER_STATUS='ACTIVE'", Long.class, email);
	}

	public String displayName(String email) {
		return db.queryForObject("SELECT DISPLAY_NAME FROM `USER` WHERE EMAIL=?", String.class, email);
	}

	@Transactional
	public UserDetails changePassword(Authentication auth, String current, String password, String confirm) {
		String email = auth.getName();
		long version = version(email);
		if (version < 1 || auth.getAuthorities().stream().noneMatch(a -> ("VERSION_" + version).equals(a.getAuthority())))
			throw new IllegalArgumentException("계정이 변경되었습니다. 다시 로그인해 주세요.");
		if (current.length() > 128 || !encoder.matches(current, loadUserByUsername(email).getPassword()))
			throw new IllegalArgumentException("현재 비밀번호가 일치하지 않습니다.");
		if (password.isBlank() || password.codePointCount(0, password.length()) < 12 || password.length() > 128)
			throw new IllegalArgumentException("새 비밀번호는 12~128자로 입력해 주세요.");
		if (!password.equals(confirm)) throw new IllegalArgumentException("새 비밀번호가 일치하지 않습니다.");
		if (current.equals(password)) throw new IllegalArgumentException("현재와 다른 비밀번호를 입력해 주세요.");
		save(email, password, version, "");
		return loadUserByUsername(email);
	}

	void save(String email, String password, long version, String name) {
		String hash = encoder.encode(password);
		if (version == 0) {
			db.update("INSERT INTO `USER` (ACCOUNT_UID, EMAIL, PASSWORD_HASH, DISPLAY_NAME, MEMBER_STATUS) VALUES (?, ?, ?, ?, 'PENDING')",
					Util.generateUID("USR"), email, hash, name);
		} else {
			int count = db.update("""
					UPDATE `USER`
					SET PASSWORD_HASH=?, AUTH_VERSION=AUTH_VERSION+1, PASSWORD_CHANGED_AT=NOW()
					WHERE EMAIL=? AND AUTH_VERSION=?
					""", hash, email, version);
			if (count != 1) throw new IllegalStateException("Expired request");
		}
	}
}

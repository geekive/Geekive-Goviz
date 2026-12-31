package com.geekive.goviz.auth;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.geekive.goviz.common.Util;

@Service
public class LoginHistory {
	public enum Event { SUCCESS, FAILURE, LOGOUT }

	public record Entry(String event, String time, String ip, String client) {}

	private static final Logger log = LoggerFactory.getLogger(LoginHistory.class);
	private final JdbcTemplate db;

	public LoginHistory(JdbcTemplate db) {
		this.db = db;
	}

	// 입력한 이메일이나 전체 User-Agent는 남기지 않고 등록된 회원만 기록한다.
	public void record(String email, Event event, HttpServletRequest request) {
		if (email == null || email.isBlank() || email.length() > 254) return;

		try {
			db.update("""
					INSERT INTO LOGIN_HISTORY (LOGIN_UID, ACCOUNT_UID, EVENT_TYPE, LOGGED_AT, IP_ADDRESS, CLIENT)
					SELECT ?, ACCOUNT_UID, ?, UTC_TIMESTAMP(6), ?, ?
					FROM `USER` WHERE EMAIL = ?
					""", Util.generateUID("LOG"), event.name(), request.getRemoteAddr(),
					client(request.getHeader("User-Agent")), AccountStore.normalize(email));
		} catch (DataAccessException e) {
			// 이력 저장 실패로 이미 완료된 인증이나 로그아웃을 중단하지 않는다.
			log.warn("로그인 이력 저장 실패 {} {}", event, e.getClass().getSimpleName());
		}
	}

	static String client(String agent) {
		if (agent == null) return "알 수 없음";
		String device = agent.contains("Android") ? "Android"
				: agent.contains("iPhone") || agent.contains("iPad") ? "iOS"
				: agent.contains("Windows") ? "Windows"
				: agent.contains("Macintosh") ? "macOS"
				: agent.contains("Linux") ? "Linux" : "기타";
		String browser = agent.contains("Edg") ? "Edge"
				: agent.contains("SamsungBrowser/") ? "Samsung Internet"
				: agent.contains("Firefox/") || agent.contains("FxiOS/") ? "Firefox"
				: agent.contains("Chrome/") || agent.contains("CriOS/") ? "Chrome"
				: agent.contains("Safari/") ? "Safari" : "기타";
		return browser + " · " + device;
	}

	public List<Entry> recent(String email) {
		return db.query("""
				SELECT H.EVENT_TYPE, DATE_FORMAT(H.LOGGED_AT + INTERVAL 9 HOUR, '%Y-%m-%d %H:%i:%s'),
				       H.IP_ADDRESS, H.CLIENT
				FROM LOGIN_HISTORY H JOIN `USER` U ON U.ACCOUNT_UID = H.ACCOUNT_UID
				WHERE U.EMAIL = ?
				ORDER BY H.LOGGED_AT DESC, H.LOGIN_UID DESC
				LIMIT 30
				""", (rs, i) -> new Entry(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)), email);
	}

	@Scheduled(cron = "0 15 3 * * *", zone = "Asia/Seoul")
	void purgeExpired() {
		db.update("DELETE FROM LOGIN_HISTORY WHERE LOGGED_AT < UTC_TIMESTAMP() - INTERVAL 90 DAY");
	}
}

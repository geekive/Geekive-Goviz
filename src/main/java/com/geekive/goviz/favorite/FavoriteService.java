package com.geekive.goviz.favorite;

import com.geekive.goviz.mapper.SettingsMapper;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.geekive.goviz.mail.GovizMailer;
import com.geekive.goviz.mapper.NoticeMapper;

@Service
public class FavoriteService {
	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final JdbcTemplate db;
	private final NoticeMapper mapper;
	private final SettingsMapper settings;
	private final GovizMailer mailer;

	public FavoriteService(JdbcTemplate db, NoticeMapper mapper, GovizMailer mailer, SettingsMapper settings) {
		this.settings = settings;
		this.db = db;
		this.mapper = mapper;
		this.mailer = mailer;
	}

	private Map<String, Object> query(String email, String source, String row) {
		var args = new HashMap<String, Object>();
		args.put("email", email);
		args.put("source", source);
		args.put("row", row);
		// 관심사업 조회에는 웹 분류 필터가 필요하지 않다.
		args.put("webTitle", "");
		args.put("webWord", "");
		return args;
	}

	@Transactional
	public void change(String email, String row, boolean save) {
		String account = db.queryForObject("SELECT ACCOUNT_UID FROM `USER` WHERE EMAIL=? FOR UPDATE", String.class, email);
		var args = query(email, null, row);
		var current = mapper.favoriteStages(args);
		if (!save) {
			for (var item : current) {
				db.update("DELETE FROM FAVORITE WHERE ACCOUNT_UID=? AND BUSINESS_UID=?", account, item.get("sourceUid"));
			}
			return;
		}
		if (!current.isEmpty()) return;
		String source = mapper.favoriteTarget(args);
		if (source == null) throw new ResponseStatusException(HttpStatus.CONFLICT);
		db.update("INSERT INTO FAVORITE (ACCOUNT_UID, BUSINESS_UID) VALUES (?,?)", account, source);

		// 등록 시 이미 보이는 공고와 규격은 이후 수집에서 다시 알리지 않는다.
		var now = LocalDateTime.now(SEOUL);
		for (var item : mapper.favoriteStages(query(email, source, null))) {
			for (var event : StageAlert.from(item, now)) {
				if (!event.key().startsWith("DUE/")) {
					db.update("""
							INSERT INTO FAVORITE_ALERT (ACCOUNT_UID, EVENT_KEY, STATUS) VALUES (?,?,'BASELINE')
							ON DUPLICATE KEY UPDATE STATUS=IF(STATUS='FAILED','BASELINE',STATUS)
							""", account, event.key());
				}
			}
		}
	}

	// 중복 실행 시 한 서버만 발송한다. 중단된 작업은 30분 뒤 다시 시도한다.
	private boolean claim(String account, String key) {
		try {
			db.update("INSERT INTO FAVORITE_ALERT (ACCOUNT_UID, EVENT_KEY, STATUS) VALUES (?,?,'SENDING')", account, key);
			return true;
		} catch (DuplicateKeyException duplicate) {
			return db.update("""
					UPDATE FAVORITE_ALERT SET STATUS='SENDING', UPDATED_AT=CURRENT_TIMESTAMP
					WHERE ACCOUNT_UID=? AND EVENT_KEY=? AND (STATUS='FAILED'
						OR (STATUS='SENDING' AND UPDATED_AT < CURRENT_TIMESTAMP - INTERVAL 30 MINUTE))
					""", account, key) == 1;
		}
	}

	// 수집이 지연되거나 실패한 날에도 마감 임박 알림은 독립적으로 확인한다.
	@Scheduled(cron = "${goviz.favorite.cron:0 30 8,13,18 * * *}", zone = "Asia/Seoul")
	public void notifyChanges() {
		if (db.queryForObject("SELECT EXISTS(SELECT 1 FROM FAVORITE)", Integer.class) == 0) return;
		var now = LocalDateTime.now(SEOUL);
		// 이미 처리한 건은 DB에 중복 INSERT를 시도하지 않는다.
		var handled = new HashSet<>(db.queryForList("""
				SELECT CONCAT(A.ACCOUNT_UID, '/', A.EVENT_KEY) FROM FAVORITE_ALERT A
				WHERE (A.STATUS IN ('BASELINE','SENT')
					OR (A.STATUS='SENDING' AND A.UPDATED_AT >= CURRENT_TIMESTAMP - INTERVAL 30 MINUTE))
				AND EXISTS (SELECT 1 FROM FAVORITE F WHERE F.ACCOUNT_UID=A.ACCOUNT_UID)
				""", String.class));
		for (var item : mapper.favoriteStages(query(null, null, null))) {
			String account = (String) item.get("accountUid");
			for (var event : StageAlert.from(item, now)) {
				if (!handled.add(account + "/" + event.key())) continue;
				if (!settings.canNotify(account, (String) item.get("sourceUid"), event.topic())) continue;
				if (!claim(account, event.key())) continue;
				String status = "SENT";
				try {
					mailer.send((String) item.get("email"), event.mail(false));
				} catch (Exception e) {
					status = "FAILED";
					LoggerFactory.getLogger(FavoriteService.class).warn("관심사업 알림 발송 실패 {}", e.getClass().getSimpleName());
				}
				db.update("UPDATE FAVORITE_ALERT SET STATUS=? WHERE ACCOUNT_UID=? AND EVENT_KEY=?", status, account, event.key());
			}
		}
	}
}

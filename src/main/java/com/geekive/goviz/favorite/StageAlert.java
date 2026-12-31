package com.geekive.goviz.favorite;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.geekive.goviz.mail.GovizMail;
import com.geekive.goviz.mapper.SettingsMapper.Topic;

record StageAlert(String key, String stage, String title, String detail) {

	Topic topic() {
		return Topic.valueOf(key.substring(0, key.indexOf('/')));
	}

	static List<StageAlert> from(Map<String, Object> row, LocalDateTime now) {
		var alerts = new ArrayList<StageAlert>();
		String spec = (String) row.get("specNo");
		String notice = (String) row.get("noticeNo");
		String match = (String) row.get("matchType");
		String note = "MODEL".equals(match) || "CANDIDATE".equals(match)
				? "\n발주계획과의 연결은 추정입니다." : "";
		if ("CONFLICT".equals(row.get("linkStatus"))) note = "\n연결 정보가 일치하지 않아 확인이 필요합니다.";

		if (spec != null && row.get("specTitle") != null) {
			String end = row.get("opinionEnd") == null ? "" : "\n의견 마감 " + row.get("opinionEnd");
			alerts.add(new StageAlert("SPEC/" + spec, "사전규격 공개", (String) row.get("specTitle"),
					"사전규격번호 " + spec + end + note));
		}
		if (notice == null || String.valueOf(row.get("kind")).contains("취소")) return alerts;

		String title = (String) row.get("title");
		String closes = (String) row.get("closes");
		LocalDateTime deadline = closes == null ? null : LocalDateTime.parse(closes.replace(' ', 'T'));
		if (deadline != null && !deadline.isAfter(now)) return alerts;

		String detail = "입찰공고번호 " + notice + "\n입찰 마감 "
				+ (closes == null ? "미정" : closes.substring(0, 16) + " (한국 시간)") + note;
		alerts.add(new StageAlert("BID/" + notice, "입찰공고 등록", title, detail));
		if (deadline != null && !deadline.toLocalDate().isAfter(now.toLocalDate().plusDays(3))) {
			alerts.add(new StageAlert("DUE/" + notice + "/" + closes, "입찰 마감 임박", title, detail));
		}
		return alerts;
	}

	GovizMail mail(boolean test) {
		return new GovizMail((test ? "[테스트] " : "") + "관심사업 · " + stage, title, detail,
				test ? "실제 사업이 아닌 발송 테스트입니다."
						: "Goviz 사업발굴에서 번호로 검색해 확인하세요.\n별표를 해제하면 해당 관심사업 알림이 중지됩니다.");
	}
}

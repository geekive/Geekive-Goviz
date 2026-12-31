package com.geekive.goviz.favorite;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class StageAlertTest {
	private final LocalDateTime now = LocalDateTime.of(2026, 12, 30, 8, 0);

	@Test
	void requiresActualSpecAndLabelsEstimatedLinks() {
		var row = new HashMap<String, Object>();
		row.put("specNo", "S-1");
		assertTrue(StageAlert.from(row, now).isEmpty());
		row.put("specTitle", "공공 플랫폼");
		row.put("matchType", "MODEL");
		var alert = StageAlert.from(row, now).getFirst();
		assertEquals("SPEC/S-1", alert.key());
		assertTrue(alert.detail().contains("추정"));
	}

	@Test
	void directBidDoesNotRequirePlanOrSpec() {
		var row = Map.<String, Object>of("noticeNo", "N-1", "title", "직접 공고");
		var alerts = StageAlert.from(row, now);
		assertEquals(1, alerts.size());
		assertEquals("BID/N-1", alerts.getFirst().key());
	}

	@Test
	void reminderStartsOnThirdCalendarDayAndStopsAtClosing() {
		var row = new HashMap<String, Object>();
		row.put("noticeNo", "N-2");
		row.put("title", "공고");
		row.put("closes", "2027-01-02 18:00:00");
		assertEquals(1, StageAlert.from(row, now.minusDays(1)).size());
		var reminder = StageAlert.from(row, now).getLast();
		assertTrue(reminder.key().startsWith("DUE/"));
		assertEquals(reminder, StageAlert.from(row, now.plusDays(3)).getLast());
		assertTrue(StageAlert.from(row, now.plusDays(3).withHour(18)).isEmpty());
		row.put("kind", "취소공고");
		assertTrue(StageAlert.from(row, now).isEmpty());
	}
}

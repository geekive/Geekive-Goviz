package com.geekive.goviz.favorite;

import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import com.geekive.goviz.mail.GovizMailer;
import com.geekive.goviz.mapper.NoticeMapper;
import com.geekive.goviz.mapper.SettingsMapper;
import com.geekive.goviz.mapper.SettingsMapper.Topic;

class FavoriteNotificationTest {
	@Test
	void rechecksConsentBeforeClaimingAnEvent() {
		var db = mock(JdbcTemplate.class);
		var settings = mock(SettingsMapper.class);
		var mapper = mock(NoticeMapper.class);
		var mailer = mock(GovizMailer.class);
		when(db.queryForObject(anyString(), eq(Integer.class))).thenReturn(1);
		when(mapper.favoriteStages(anyMap())).thenReturn(List.of(Map.of(
				"accountUid", "user", "sourceUid", "business", "specNo", "spec", "specTitle", "test")));
		when(settings.canNotify("user", "business", Topic.SPEC)).thenReturn(false);
		new FavoriteService(db, mapper, mailer, settings).notifyChanges();
		verify(settings).canNotify("user", "business", Topic.SPEC);
		verifyNoInteractions(mailer);
		verify(db, never()).update(anyString(), anyString(), anyString());
	}
}

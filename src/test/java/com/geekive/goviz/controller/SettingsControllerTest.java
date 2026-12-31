package com.geekive.goviz.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.security.Principal;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.geekive.goviz.mapper.SettingsMapper;
import com.geekive.goviz.mapper.SettingsMapper.MailPreferences;
import com.geekive.goviz.mapper.SettingsMapper.Topic;
import com.geekive.goviz.collect.NoticeScheduler;

class SettingsControllerTest {
	private final SettingsMapper settings = mock(SettingsMapper.class);
	private final SettingsController controller = new SettingsController(settings);
	private final Principal user = () -> "member@example.org";

	@Test
	void mailSettingBelongsToSignedInMember() {
		var mixed = new MailPreferences(true, false, true);
		when(settings.mailPreferences(user.getName())).thenReturn(mixed);
		assertEquals(mixed, controller.mail(user, Topic.BID, false));
		verify(settings).setMail(user.getName(), Topic.BID, false);
		verify(settings, never()).setCollection(anyString(), anyBoolean());
	}

	@Test
	void bulkChangeIsScopedToTheCurrentUser() {
		controller.mail(user, Topic.ALL, false);
		verify(settings).setMail(user.getName(), Topic.ALL, false);
	}

	@Test
	void ordinaryMembersCannotReadOrChangeServiceSettings() {
		assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
				() -> controller.collection(user)).getStatusCode());
		assertThrows(ResponseStatusException.class, () -> controller.collection(user, true));
		verify(settings, never()).setCollection(anyString(), anyBoolean());
	}

	@Test
	void adminCanToggleCollectionIndependently() {
		when(settings.isAdmin(user.getName())).thenReturn(true);
		when(settings.collectionEnabled()).thenReturn(false, true);
		assertFalse(controller.collection(user, false).enabled());
		assertTrue(controller.collection(user, true).enabled());
		verify(settings).setCollection(user.getName(), false);
		verify(settings).setCollection(user.getName(), true);
		verify(settings, never()).setMail(anyString(), any(), anyBoolean());
	}

	@Test
	void disabledOrAlreadyClaimedRunReturnsBeforeContactingCollectors() {
		when(settings.claimCollection(anyLong())).thenReturn(0);
		new NoticeScheduler(null, null, null, null, null, settings, "unused").collect();
		verify(settings).claimCollection(anyLong());
	}
}

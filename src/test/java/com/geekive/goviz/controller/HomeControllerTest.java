package com.geekive.goviz.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import com.geekive.goviz.auth.AccountStore;
import com.geekive.goviz.mapper.MenuMapper;
import com.geekive.goviz.mapper.OfficeMapper;
import com.geekive.goviz.mapper.SettingsMapper;

class HomeControllerTest {
	private final MenuMapper menus = mock(MenuMapper.class);
	private final SettingsMapper settings = mock(SettingsMapper.class);
	private final OfficeMapper office = mock(OfficeMapper.class);
	private final HomeController controller = new HomeController(menus, mock(AccountStore.class), settings, office);
	private final Map<String, Object> discovery = Map.of("code", "discovery");
	private final Map<String, Object> recommendation = Map.of("code", "recommendation", "route", "#recommendation");

	private ExtendedModelMap home(String user) {
		var model = new ExtendedModelMap();
		controller.home(model, () -> user);
		assertEquals(List.of(discovery), model.get("menus"));
		return model;
	}

	@Test
	void onlyManagersSeeTheDiscoveryAction() {
		when(menus.list()).thenReturn(List.of(discovery, recommendation));
		when(settings.isAdmin("owner")).thenReturn(true);
		when(office.manager("manager")).thenReturn(true);
		assertEquals(recommendation, home("owner").get("recommendationMenu"));
		assertEquals(recommendation, home("manager").get("recommendationMenu"));
		assertFalse(home("staff").containsKey("recommendationMenu"));
	}

	@Test
	void disabledMenuStaysHidden() {
		when(menus.list()).thenReturn(List.of(discovery));
		when(settings.isAdmin("owner")).thenReturn(true);
		assertFalse(home("owner").containsKey("recommendationMenu"));
	}
}

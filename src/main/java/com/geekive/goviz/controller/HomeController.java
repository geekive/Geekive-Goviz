package com.geekive.goviz.controller;

import com.geekive.goviz.mapper.SettingsMapper;
import com.geekive.goviz.mapper.OfficeMapper;

import com.geekive.goviz.auth.AccountStore;
import com.geekive.goviz.mapper.MenuMapper;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

	private final AccountStore accounts;
	private final SettingsMapper settings;
	private final OfficeMapper office;
	private final MenuMapper mapper;

	public HomeController(MenuMapper mapper, AccountStore accounts, SettingsMapper settings, OfficeMapper office) {
		this.office = office;
		this.settings = settings;
		this.accounts = accounts;
		this.mapper = mapper;
	}

	@GetMapping("/")
	public String home(Model model, java.security.Principal principal) {
		String name = accounts.displayName(principal.getName());
		model.addAttribute("displayName", name);
		boolean admin = settings.isAdmin(principal.getName());
		model.addAttribute("email", principal.getName());
		boolean manager = admin || office.manager(principal.getName());
		model.addAttribute("admin", admin);
		model.addAttribute("manager", manager);
		var menus = mapper.list();
		if (manager) {
			menus.stream().filter(menu -> "recommendation".equals(menu.get("code"))).findFirst()
					.ifPresent(menu -> model.addAttribute("recommendationMenu", menu));
		}
		model.addAttribute("menus", menus.stream()
				.filter(menu -> switch (String.valueOf(menu.get("code"))) {
					case "system", "members", "filters", "settings" -> admin;
					case "office", "company", "credentials", "performance" -> manager;
					case "recommendation" -> false;
					default -> true;
				}).toList());

		return "home";
	}
}

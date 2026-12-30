package com.geekive.goviz.controller;

import com.geekive.goviz.auth.AccountStore;
import com.geekive.goviz.mapper.MenuMapper;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

	private final AccountStore accounts;
	private final MenuMapper mapper;

	public HomeController(MenuMapper mapper, AccountStore accounts) {
		this.accounts = accounts;
		this.mapper = mapper;
	}

	@GetMapping("/")
	public String home(Model model, java.security.Principal principal) {
		String name = accounts.displayName(principal.getName());
		model.addAttribute("displayName", name);
		model.addAttribute("initial", name.substring(0, name.offsetByCodePoints(0, 1)));
		model.addAttribute("menus", mapper.list());

		return "home";
	}
}

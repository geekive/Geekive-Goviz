package com.geekive.goviz.controller;

import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.geekive.goviz.mapper.SettingsMapper;
import com.geekive.goviz.mapper.SettingsMapper.MailPreferences;
import com.geekive.goviz.mapper.SettingsMapper.Topic;

@RestController
public class SettingsController {
	private final SettingsMapper settings;

	public SettingsController(SettingsMapper settings) {
		this.settings = settings;
	}

	public record State(boolean enabled) {}

	@GetMapping("/account/favorite-mail")
	public MailPreferences mail(Principal principal) {
		return settings.mailPreferences(principal.getName());
	}

	@PostMapping("/account/favorite-mail")
	public MailPreferences mail(Principal principal, @RequestParam("topic") Topic topic,
			@RequestParam("enabled") boolean enabled) {
		settings.setMail(principal.getName(), topic, enabled);
		return mail(principal);
	}

	private void requireAdmin(Principal principal) {
		if (!settings.isAdmin(principal.getName())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN);
		}
	}

	@GetMapping("/settings/collection")
	public State collection(Principal principal) {
		requireAdmin(principal);
		return new State(settings.collectionEnabled());
	}

	@PostMapping("/settings/collection")
	public State collection(Principal principal, @RequestParam("enabled") boolean enabled) {
		requireAdmin(principal);
		settings.setCollection(principal.getName(), enabled);
		return collection(principal);
	}
}

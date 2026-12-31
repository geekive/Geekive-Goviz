package com.geekive.goviz.controller;

import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.geekive.goviz.mapper.OfficeMapper;
import com.geekive.goviz.mapper.SettingsMapper;
import com.geekive.goviz.recommendation.PromptService;
import com.geekive.goviz.recommendation.PromptService.Group;
import com.geekive.goviz.recommendation.PromptService.Settings;

@RestController
@RequestMapping("/office/prompt")
public class PromptController {
	private final PromptService prompts;
	private final OfficeMapper office;
	private final SettingsMapper settings;

	public PromptController(PromptService prompts, OfficeMapper office, SettingsMapper settings) {
		this.prompts = prompts;
		this.office = office;
		this.settings = settings;
	}

	private void requireManager(Principal user) {
		if (!settings.isAdmin(user.getName()) && !office.manager(user.getName()))
			throw new ResponseStatusException(HttpStatus.FORBIDDEN);
	}

	public record Form(List<Group> groups, Settings settings) {}
	public record Edit(Settings original, Settings settings) {}

	@GetMapping
	public Form read(Principal user) {
		requireManager(user);
		return new Form(PromptService.GROUPS, prompts.read());
	}

	@PostMapping
	public Form save(Principal user, @RequestBody Edit edit) {
		requireManager(user);
		return new Form(PromptService.GROUPS, prompts.save(edit.original(), edit.settings()));
	}
}

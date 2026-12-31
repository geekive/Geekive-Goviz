package com.geekive.goviz.controller;

import com.geekive.goviz.collect.FilterRules;
import com.geekive.goviz.common.Util;

import java.util.*;

import com.geekive.goviz.mapper.FilterMapper;
import com.geekive.goviz.mapper.NoticeMapper;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/filters")
public class FilterController {

	private final FilterMapper mapper;

	private final NoticeMapper notices;

	public FilterController(FilterMapper mapper, NoticeMapper notices) {
		this.notices = notices;
		this.mapper = mapper;
	}

	@GetMapping
	public List<Map<String, Object>> list() {
		return mapper.list();
	}

	@PostMapping("/preview")
	public Map<String, Object> preview(
			@RequestParam("title") String title) {
		if (title.isBlank() || title.length() > 1000)
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		var rules = new FilterRules(mapper);
		var params = rules.patterns();
		params.put("title", title);
		return Map.of("decision", rules.decide(title), "labels", notices.preview(params));
	}

	@PostMapping
	public void save(
			@RequestParam(name = "id", defaultValue = "0") String id,
			@RequestParam("type") String type,
			@RequestParam("keyword") String keyword,
			@RequestParam("mode") String mode,
			@RequestParam(name = "skipPrefix", defaultValue = "") String skipPrefix,
			@RequestParam(name = "skipSuffix", defaultValue = "") String skipSuffix,
			@RequestParam("enabled") boolean enabled) {
		keyword = keyword.strip();
		if (!FilterRules.validType(type)
				|| skipPrefix.length() > 160 || skipSuffix.length() > 160
				|| (skipPrefix + skipSuffix).chars().anyMatch(Character::isISOControl)
				|| !Set.of("CONTAINS", "WORD").contains(mode)
				|| keyword.isBlank() || keyword.length() > 80 || (!id.equals("0") && !id.matches("FLT-[a-f0-9]{32}"))
				|| keyword.chars().anyMatch(Character::isISOControl))
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		try {
			Map<String, Object> filter = Map.of("id", id.equals("0") ? Util.generateUID("FLT") : id, "type", type,
					"keyword", keyword, "mode", mode, "enabled", enabled,
					"skipPrefix", skipPrefix.strip(), "skipSuffix", skipSuffix.strip());
			if (id.equals("0"))
				mapper.insert(filter);
			else if (mapper.update(filter) == 0)
				throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		} catch (DuplicateKeyException e) {
			throw new ResponseStatusException(HttpStatus.CONFLICT);
		}
	}

	@PostMapping("/delete")
	public void delete(@RequestParam("id") String id) {
		if (mapper.delete(id) == 0)
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
	}
}

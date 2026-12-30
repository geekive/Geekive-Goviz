package com.geekive.goviz.controller;

import java.util.Map;

import com.geekive.goviz.mapper.PlanMapper;

import org.springframework.web.bind.annotation.*;

@RestController
public class PlanController {

	private final PlanMapper mapper;

	public PlanController(PlanMapper mapper) {
		this.mapper = mapper;
	}

	@GetMapping("/plans")
	public Map<String, Object> plans(
			@RequestParam(name = "q", defaultValue = "") String keyword,
			@RequestParam(name = "month", defaultValue = "") String month,
			@RequestParam(name = "page", defaultValue = "1") int page) {
		Map<String, Object> args = Map.of("q", keyword.strip(), "month", month, "offset",
				(Math.clamp(page, 1, 1000000) - 1) * 15);
		return Map.of("total", mapper.count(args), "items", mapper.list(args));
	}
}

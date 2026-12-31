package com.geekive.goviz.controller;

import java.util.List;

import com.geekive.goviz.mapper.FilterMapper;
import com.geekive.goviz.collect.FilterRules;

import java.util.Map;

import com.geekive.goviz.mapper.NoticeMapper;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notices")
public class NoticeController {

	private final NoticeMapper mapper;

	private final FilterMapper filters;

	private Map<String, String> webPatterns() {
		var rules = new FilterRules(filters);

		return Map.of("webTitle", rules.webPattern(false), "webWord", rules.webPattern(true));
	}

	public NoticeController(NoticeMapper mapper, FilterMapper filters) {
		this.filters = filters;
		this.mapper = mapper;
	}

	@GetMapping
	public Map<String, Object> list(
			java.security.Principal principal,
			@RequestParam(name = "favorite", defaultValue = "false") boolean favorite,
			@RequestParam(name = "savedOffset", defaultValue = "-1") int savedOffset,
			@RequestParam(name = "q", defaultValue = "") String q,
			@RequestParam(name = "category", defaultValue = "") String category,
			@RequestParam(name = "work", defaultValue = "") String work,
			@RequestParam(name = "status", defaultValue = "") String status,
			@RequestParam(name = "due", defaultValue = "0") int due,
			@RequestParam(name = "sort", defaultValue = "due") String sort,
			@RequestParam(name = "stage", defaultValue = "") String stage,
			@RequestParam(name = "month", defaultValue = "") String month,
			@RequestParam(name = "page", defaultValue = "1") int page) {
		var args = new java.util.HashMap<String, Object>(webPatterns());

		args.putAll(Map.of(
				"q"         , q.strip(),
				"category"  , category,
				"work"      , work,
				"status"    , status,
				"due"       , due,
				"sort"      , sort,
				"offset"    , (Math.clamp(page, 1, 1000000) - 1) * 10));

		if (!stage.isBlank()) {
			args.put("email", principal.getName());
			args.put("favorite", favorite);
			// 관심사업은 해제 후 남은 카드 수부터 이어서 읽는다.
			if (favorite && savedOffset >= 0) args.put("offset", savedOffset);
			args.put("stage", stage);
			args.put("month", month);

			var items = mapper.discover(args);
			var total = items.isEmpty() ? 0 : items.getFirst().get("totalRows");

			return Map.of("total", total, "items", items);
		}

		int count = mapper.count(args);

		return Map.of("total", count, "items", mapper.list(args));
	}

	@GetMapping("/dashboard")
	public Map<String, Object> dashboard() {
		var args = webPatterns();

		return Map.of(
				"metrics"   , mapper.metrics(args),
				"days"      , mapper.days(args),
				"soon"      , mapper.soon(args),
				"items"     , mapper.candidates(args));
	}

	@GetMapping("/detail")
	public List<Map<String, Object>> detail(@RequestParam("no") String no) {
		return mapper.detail(no);
	}
}

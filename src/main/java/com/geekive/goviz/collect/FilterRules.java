package com.geekive.goviz.collect;

import java.util.*;
import java.util.regex.Pattern;

import com.geekive.goviz.mapper.FilterMapper;

public final class FilterRules {

	private record Rule(String type, String keyword, boolean word, Pattern pattern) {
	}

	private final List<Rule> rules;

	public FilterRules(FilterMapper mapper) {
		rules = mapper.active().stream().map(row -> {
			String	keyword	= row.get("keyword");
			boolean	word	= "WORD".equals(row.get("mode"));
			String	literal	= Pattern.quote(word ? keyword : keyword.replace(" ", ""));

			if (word) {
				String border = keyword.matches("[a-zA-Z/]+") ? "[^a-z]" : "[^가-힣a-z0-9]";
				literal = "(^|" + border + ")" + literal + "(" + border + "|$)";
			}

			return new Rule(row.get("type"), keyword, word, Pattern.compile(literal, Pattern.CASE_INSENSITIVE));
		}).toList();
	}

	public record Decision(boolean save, String type, String keyword) {
	}

	public Decision decide(String title, boolean info) {
		String compact = title.replace(" ", "");

		for (var rule : rules) {
			if (rule.pattern.matcher(rule.word ? title : compact).find()) {
				return new Decision(!rule.type.equals("EXCLUDE"), rule.type, rule.keyword);
			}
		}

		return new Decision(info, info ? "INFO" : "NONE", "");
	}

	// MariaDB PCRE와 수집기가 동일한 리터럴 단어 및 경계 규칙을 사용한다.
	public String webPattern(boolean word) {
		return rules.stream().filter(r -> r.type.equals("WEB") && r.word == word).map(r -> r.pattern.pattern())
				.reduce((a, b) -> a + "|" + b).orElse("(?!)");
	}
}

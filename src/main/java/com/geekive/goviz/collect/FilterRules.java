package com.geekive.goviz.collect;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.geekive.goviz.mapper.FilterMapper;

public final class FilterRules {

	private static final Set<String> FIELDS = Set.of(
			"WEB", "WEB_HINT", "BUSINESS", "MOBILE", "DATA", "CLOUD", "SECURITY", "OTHER");
	private static final Set<String> WORK = Set.of("MAINTAIN", "BUILD", "UPGRADE", "CONSULT");

	public static boolean validType(String type) {
		return FIELDS.contains(type) || WORK.contains(type) || "REVIEW".equals(type) || "EXCLUDE".equals(type);
	}

	public record Decision(boolean save, String type, String keyword) {}

	private record Rule(String type, String keyword, boolean word, Pattern pattern) {}

	private final List<Rule> rules;

	public FilterRules(FilterMapper mapper) {
		rules = mapper.active().stream().map(FilterRules::compile).toList();
	}

	// 관리자가 입력한 문구는 항상 일반 문자로 취급한다. 앞말은 길이가 달라도 되도록 각각 검사한다.
	private static Rule compile(Map<String, String> row) {
		String keyword = row.get("keyword");
		boolean word = "WORD".equals(row.get("mode"));
		String literal = Pattern.quote(normalize(keyword, word));

		if (word) {
			String border = keyword.matches("[a-zA-Z/]+") ? "[a-z]" : "[가-힣a-z0-9]";
			literal = "(?<!" + border + ")" + literal + "(?!" + border + ")";
		}

		StringBuilder expression = new StringBuilder();
		for (String prefix : row.getOrDefault("skipPrefix", "").split(",")) {
			if (!prefix.isBlank())
				expression.append("(?<!").append(Pattern.quote(normalize(prefix, word))).append(")");
		}
		expression.append(literal);
		for (String suffix : row.getOrDefault("skipSuffix", "").split(",")) {
			if (!suffix.isBlank())
				expression.append("(?!").append(Pattern.quote(normalize(suffix, word))).append(")");
		}

		return new Rule(row.get("type"), keyword, word, Pattern.compile(expression.toString(), Pattern.CASE_INSENSITIVE));
	}

	private static String normalize(String value, boolean word) {
		return word ? value.strip() : value.replace(" ", "");
	}

	public Decision decide(String title) {
		String compact = normalize(title, false);
		Decision result = new Decision(false, "NONE", "");

		for (Rule rule : rules) {
			boolean excluded = rule.type.equals("EXCLUDE");
			if (!excluded && !FIELDS.contains(rule.type)) continue;
			if (!excluded && result.save && !"OTHER".equals(result.type)) continue;
			if (!rule.pattern.matcher(rule.word ? title : compact).find()) continue;
			if (excluded) return new Decision(false, rule.type, rule.keyword);
			result = new Decision(true, rule.type, rule.keyword);
		}
		return result;
	}

	// 수집·미리보기·검색에 동일한 패턴을 바인딩한다. 빈 분류는 아무 제목에도 일치하지 않는다.
	public Map<String, String> patterns() {
		Map<String, String> result = new HashMap<>();
		var types = Stream.concat(FIELDS.stream(), WORK.stream()).collect(Collectors.toSet());
		types.add("REVIEW");
		for (String type : types) {
			for (boolean word : new boolean[] { false, true }) {
				String pattern = rules.stream()
						.filter(rule -> rule.type.equals(type) && rule.word == word)
						.map(rule -> rule.pattern.pattern())
						.collect(Collectors.joining("|"));
				result.put(type + (word ? "_WORD" : "_TEXT"), pattern.isEmpty() ? "(?!)" : pattern);
			}
		}
		return result;
	}
}

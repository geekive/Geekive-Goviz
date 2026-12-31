package com.geekive.goviz.collect;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.geekive.goviz.mapper.FilterMapper;

class FilterRulesTest {

	private FilterRules rules(List<Map<String, String>> active) {
		var mapper = mock(FilterMapper.class);
		when(mapper.active()).thenReturn(active);
		return new FilterRules(mapper);
	}

	@Test
	void eachFieldCollectsWithoutSeparateIncludeRule() {
		for (String type : List.of("WEB", "WEB_HINT", "BUSINESS", "MOBILE", "DATA", "CLOUD", "SECURITY", "OTHER")) {
			var rules = rules(List.of(Map.of("type", type, "keyword", "예시분야", "mode", "CONTAINS")));
			assertTrue(rules.decide("예시 분야 운영").save(), type);
		}
	}

	@Test
	void exclusionBeatsWebEvenWhenOrderedLast() {
		var rules = rules(List.of(
				Map.of("type", "WEB", "keyword", "홈페이지", "mode", "CONTAINS"),
				Map.of("type", "EXCLUDE", "keyword", "장비구매", "mode", "CONTAINS")));
		assertTrue(rules.decide("홈 페이지 유지관리").save());
		var decision = rules.decide("홈페이지 장비 구매");
		assertFalse(decision.save());
		assertEquals("EXCLUDE", decision.type());
	}

	@Test
	void workAndReviewOnlyClassify() {
		for (String type : List.of("MAINTAIN", "BUILD", "UPGRADE", "CONSULT", "REVIEW")) {
			var rules = rules(List.of(Map.of("type", type, "keyword", "단어", "mode", "CONTAINS")));
			assertFalse(rules.decide("예시 단어").save());
			assertTrue(Pattern.compile(rules.patterns().get(type + "_TEXT")).matcher("예시단어").find());
		}
	}

	@Test
	void contextAndWordBoundariesUseLiteralKeywords() {
		var rules = rules(List.of(
				Map.of("type", "DATA", "keyword", "데이터", "mode", "CONTAINS", "skipSuffix", "센터"),
				Map.of("type", "DATA", "keyword", "AI", "mode", "WORD"),
				Map.of("type", "WEB", "keyword", "A+B", "mode", "CONTAINS"),
				Map.of("type", "BUILD", "keyword", "구축", "mode", "CONTAINS", "skipPrefix", "재, 확대, 확장")));
		assertFalse(rules.decide("데이터 센터").save());
		assertTrue(rules.decide("데이터 분석").save());
		assertFalse(rules.decide("TRAIN").save());
		assertTrue(rules.decide("ai 분석").save());
		assertFalse(rules.decide("AAB").save());
		assertTrue(rules.decide("A+B").save());
		Pattern build = Pattern.compile(rules.patterns().get("BUILD_TEXT"));
		assertFalse(build.matcher("재구축 및 확대구축").find());
		assertTrue(build.matcher("신규구축").find());
		assertFalse(Pattern.compile(rules.patterns().get("CLOUD_TEXT")).matcher("임의문자").find());
	}
}

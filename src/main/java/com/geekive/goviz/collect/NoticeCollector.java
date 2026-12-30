package com.geekive.goviz.collect;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

public final class NoticeCollector {

	static final String		API		= "https://apis.data.go.kr/1230000/ad/BidPublicInfoService02/getBidPblancListInfoServc02";
	static final JsonMapper	JSON	= new JsonMapper();
	static final HttpClient	HTTP	= HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	static final String[]	fields	= { "bidNtceNo", "bidNtceOrd", "bidNtceNm", "ntceInsttNm", "dminsttNm",
			"ntceKindNm", "bidNtceDt", "bidBeginDt", "bidClseDt", "opengDt", "asignBdgtAmt", "presmptPrce", "infoBizYn",
			"cntrctCnclsMthdNm", "sucsfbidMthdNm", "bidNtceDtlUrl", "orderPlanUntyNo", "bfSpecRgstNo" };

	static String value(JsonNode item, String field) {
		String s = item.path(field).asString("").strip();

		return s.isEmpty() ? null : s;
	}

	static JsonNode page(String api, String extra, String day, int page, String key) throws Exception {
		if (key == null || key.isBlank())
			throw new IllegalStateException("goviz.service-key");
		return page(api, extra, day, day, page, key);
	}

	static JsonNode page(String api, String extra, String day, String end, int page, String key) throws Exception {
		String query = "?type=json&inqryDiv=1" + extra + "&inqryBgnDt=" + day + "0000&inqryEndDt=" + end
				+ "2359&pageNo=" + page + "&numOfRows=999&serviceKey="
				+ java.net.URLEncoder.encode(key, java.nio.charset.StandardCharsets.UTF_8);
		return request(api, query);
	}

	static JsonNode lookup(String api, int division, String field, String number, String key) throws Exception {
		if (key == null || key.isBlank() || !number.matches("[A-Za-z0-9_-]+"))
			throw new IllegalArgumentException("Missing key or invalid identifier");

		return request(api, "?type=json&numOfRows=100&pageNo=1&inqryDiv=" + division + "&" + field + "=" + number
				+ "&serviceKey=" + java.net.URLEncoder.encode(key, java.nio.charset.StandardCharsets.UTF_8));
	}

	private static JsonNode request(String api, String query) throws Exception {
		try {
			var	req	= HttpRequest.newBuilder(URI.create(api + query)).timeout(Duration.ofSeconds(45)).build();
			var	res	= HTTP.send(req, HttpResponse.BodyHandlers.ofString());
			if (res.statusCode() != 200)
				throw new IOException("HTTP " + res.statusCode());
			var r = JSON.readTree(res.body()).path("response");
			if (!"00".equals(value(r.path("header"), "resultCode")))
				throw new IOException("API response");
			return r.path("body");
		} catch (InterruptedException e) {
			throw e;
		} catch (Exception e) {
			// URL에는 인증키가 있으므로 예외 원문을 전달하지 않는다.
			throw new IOException("Procurement request failed: " + e.getClass().getSimpleName());
		}
	}

	static Map<String, String> row(JsonNode item) {
		Map<String, String> values = new HashMap<>();

		for (String field : fields)
			values.put(field, value(item, field));
		var files = JSON.createArrayNode();

		for (int i = 1; i <= 10; i++) {
			String url = value(item, "ntceSpecDocUrl" + i);
			if (url != null)
				files.addObject().put("url", url).put("name", value(item, "ntceSpecFileNm" + i));
		}
		values.put("files", files.toString());

		return values;
	}

	public static int collectDay(CollectionStore store, String key, LocalDate date) throws Exception {
		String					day		= date.format(DateTimeFormatter.BASIC_ISO_DATE);
		Map<String, JsonNode>	unique	= new LinkedHashMap<>();
		int						total	= -1;

		for (int n = 1; n <= 100; n++) {
			JsonNode body = page(API, "", day, n, key);
			total = body.path("totalCount").asInt(-1);
			if (total < 0)
				throw new IOException("Missing totalCount");
			if (total == 0)
				break;
			JsonNode items = body.path("items");
			if (!items.isArray() || items.isEmpty())
				throw new IOException("Incomplete page");
			int before = unique.size();

			for (JsonNode item : items) {
				String	no	= value(item, "bidNtceNo");
				String	ord	= value(item, "bidNtceOrd");
				if (no == null || ord == null)
					throw new IOException("Missing notice identifier");
				unique.put(no + ":" + ord, item);
			}

			if (unique.size() >= total || before == unique.size())
				break;
		}

		if (unique.size() != total)
			throw new IOException("Incomplete day " + day);
		if (total == 0)
			return 0;

		// 전체 페이지 검증 후 선별한다. 같은 공고의 변경·취소 차수도 함께 보존한다.
		FilterRules	rules		= store.rules();
		Set<String>	selected	= new HashSet<>();

		for (JsonNode item : unique.values()) {
			if (rules.decide(Objects.toString(value(item, "bidNtceNm"), ""),
					"Y".equalsIgnoreCase(value(item, "infoBizYn"))).save())
				selected.add(value(item, "bidNtceNo"));
		}

		Set<String> followUp = new HashSet<>();

		for (JsonNode item : unique.values()) {
			String no = value(item, "bidNtceNo");
			if (!selected.contains(no) && !"000".equals(value(item, "bidNtceOrd")))
				followUp.add(no);
		}

		if (!followUp.isEmpty())
			selected.addAll(store.existing(followUp));
		var rows = unique.values().stream().filter(item -> selected.contains(value(item, "bidNtceNo")))
				.map(NoticeCollector::row).toList();
		return store.saveNotices(rows);
	}
}

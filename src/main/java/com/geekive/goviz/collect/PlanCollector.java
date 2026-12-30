package com.geekive.goviz.collect;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import tools.jackson.databind.JsonNode;

import static com.geekive.goviz.collect.NoticeCollector.value;

public final class PlanCollector {

	static final String API		= "https://apis.data.go.kr/1230000/ao/OrderPlanSttusService/getOrderPlanSttusListServc";
	private static final DateTimeFormatter	MONTH	= DateTimeFormatter.ofPattern("yyyyMM");

	public static int collectDay(CollectionStore store, String key, LocalDate date) throws Exception {
		String	range		= "&orderBgnYm=" + date.format(MONTH) + "&orderEndYm=" + date.plusMonths(11).format(MONTH);
		String	day			= date.format(DateTimeFormatter.BASIC_ISO_DATE);
		var		rules		= store.rules();
		var		selected	= new LinkedHashMap<String, JsonNode>();
		int		received	= 0, total = -1;

		for (int page = 1; page <= 100; page++) {
			var body = NoticeCollector.page(API, range, day, page, key);
			total = body.path("totalCount").asInt(-1);
			if (total == 0 && received == 0)
				return 0;
			var items = body.path("items");
			if (total < 0 || !items.isArray() || items.isEmpty())
				throw new IOException("Invalid plan response");
			for (var item : items) {
				received++;
				String	no		= value(item, "orderPlanUntyNo");
				String	title	= value(item, "bizNm");
				if (no == null || title == null)
					continue;
				if (rules.decide(title, false).save())
					selected.put(no, item);
			}

			if (received >= total)
				break;
		}

		if (received != total)
			throw new IOException("Incomplete plan day");
		if (selected.isEmpty())
			return 0;
		List<Map<String, String>> rows = new ArrayList<>();

		for (var item : selected.values())
			rows.add(row(item));

		return store.savePlans(rows);
	}

	static Map<String, String> row(JsonNode item) {
		Map<String, String> row = new HashMap<>();

		for (String field : List.of("orderPlanUntyNo", "bizNm", "orderInsttNm", "orderYear", "orderMnth",
				"sumOrderAmt", "cntrctMthdNm", "nticeDt")) {
			row.put(field, value(item, field));
		}
		return row;
	}
}

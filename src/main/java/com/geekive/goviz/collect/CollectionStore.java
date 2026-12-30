package com.geekive.goviz.collect;

import java.util.HashMap;
import java.util.List;

import com.geekive.goviz.common.Util;
import com.geekive.goviz.mapper.BusinessMapper;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.geekive.goviz.mapper.FilterMapper;
import com.geekive.goviz.mapper.NoticeMapper;
import com.geekive.goviz.mapper.PlanMapper;

@Component
public class CollectionStore {

	private final BusinessMapper		businesses;
	private final FilterMapper			filters;
	private final NoticeMapper			notices;
	private final PlanMapper			plans;
	private final TransactionTemplate	transactions;

	public CollectionStore(BusinessMapper businesses, FilterMapper filters, NoticeMapper notices, PlanMapper plans,
			TransactionTemplate transactions) {
		this.businesses = businesses;
		this.filters = filters;
		this.notices = notices;
		this.plans = plans;
		this.transactions = transactions;
	}

	FilterRules rules() {
		return new FilterRules(filters);
	}

	List<String> existing(Set<String> numbers) {
		return notices.existing(numbers);
	}

	int saveNotices(List<Map<String, String>> rows) {
		return save(rows, "NOTICE", "bidNtceNo", "BID", notices::upsert);
	}

	int savePlans(List<Map<String, String>> rows) {
		return save(rows, "PLAN", "orderPlanUntyNo", "PLN", plans::upsert);
	}

	// 외부 API 요청은 트랜잭션 밖에서 처리하고 하루치 쓰기만 한 번에 커밋한다.
	private int save(
			List<Map<String, String>> rows,
			String source,
			String number,
			String prefix,
			Consumer<List<Map<String, String>>> upsert) {
		if (rows.isEmpty())
			return 0;
		transactions.executeWithoutResult(status -> {
			for (int start = 0; start < rows.size(); start += 100) {
				List<Map<String, String>> batch = rows.subList(start, Math.min(start + 100, rows.size())).stream()
						.map(row -> withIds(row, number, prefix)).toList();
				businesses.ensure(source, batch);
				upsert.accept(batch);
			}
		});

		return rows.size();
	}

	private static Map<String, String> withIds(Map<String, String> row, String number, String prefix) {
		var values = new HashMap<>(row);
		values.put("sourceNo", row.get(number));
		values.put("businessUid", Util.generateUID("BIZ"));
		values.put("uid", Util.generateUID(prefix));

		return values;
	}
}

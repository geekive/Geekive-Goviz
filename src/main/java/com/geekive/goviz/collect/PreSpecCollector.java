package com.geekive.goviz.collect;

import static com.geekive.goviz.collect.NoticeCollector.value;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.geekive.goviz.common.Util;
import com.geekive.goviz.mapper.FilterMapper;
import com.geekive.goviz.mapper.PreSpecMapper;
import com.geekive.goviz.mapper.PreSpecMapper.Plan;
import com.geekive.goviz.mapper.PreSpecMapper.Spec;

import tools.jackson.databind.JsonNode;

@Component
public class PreSpecCollector {

	static final String API = "https://apis.data.go.kr/1230000/ao/HrcspSsstndrdInfoService/getPublicPrcureThngInfoServc";
	private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

	private final FilterMapper filters;
	private final PreSpecMapper mapper;
	private final TransactionTemplate transactions;

	public PreSpecCollector(PreSpecMapper mapper, TransactionTemplate transactions, FilterMapper filters) {
		this.filters = filters;
		this.mapper = mapper;
		this.transactions = transactions;
	}

	// 신규 계획보다 먼저 공개된 규격도 확인하고, 서버 중단 기간은 마지막 정상 조회일부터 보충한다.
	public int refresh(String key) throws Exception {
		return refresh(key, 7);
	}

	public int refresh(String key, int days) throws Exception {
		if (key == null || key.isBlank())
			throw new IllegalStateException("goviz.service-key");

		var plans = mapper.targets();
		var rules = new FilterRules(filters);

		var now   = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
		var today = now.toLocalDate();
		var start = plans.stream().map(Plan::since).filter(Objects::nonNull)
				.min(LocalDate::compareTo).orElse(today).minusDays(1);
		if (start.isAfter(today.minusDays(days - 1L)))
			start = today.minusDays(days - 1L);

		var index = new PlanIndex(plans, new SpecModel(plans, mapper.samples()));
		Map<String, Spec> matches = new HashMap<>();

		while (!start.isAfter(today)) {
			var end = start.plusDays(6).isAfter(today) ? today : start.plusDays(6);

			for (var item : readRange(start, end, key)) {
				var spec = index.match(item);
				if (spec == null && rules.decide(Objects.toString(value(item, "prdctClsfcNoNm"), ""), false).save())
					spec = index.describe(item, null, "STANDALONE");

				if (spec != null)
					matches.put(spec.no(), spec);
			}
			start = end.plusDays(1);
		}

		// 모든 페이지가 유효할 때만 상태와 확인 시각을 함께 반영한다.
		transactions.executeWithoutResult(status -> {
			batches(List.copyOf(matches.values()), mapper::upsert);
			batches(plans, batch -> mapper.checked(batch, now));
		});

		return matches.size();
	}

	private static <T> void batches(List<T> rows, Consumer<List<T>> action) {
		for (int i = 0; i < rows.size(); i += 500)
			action.accept(rows.subList(i, Math.min(i + 500, rows.size())));
	}

	private static List<JsonNode> readRange(LocalDate start, LocalDate end, String key) throws Exception {
		Map<String, JsonNode> items = new HashMap<>();
		int total = -1;

		for (int page = 1; page <= 100; page++) {
			var body = NoticeCollector.page(API, "", start.format(DAY), end.format(DAY), page, key);
			int count = body.path("totalCount").asInt(-1);
			if (count < 0 || (page > 1 && count != total))
				throw new IOException("Invalid pre-spec count");

			total = count;
			if (total == 0)
				return List.of();

			var rows = body.path("items");
			if (!rows.isArray() || rows.isEmpty())
				throw new IOException("Incomplete pre-spec page");

			for (var row : rows) {
				String no = value(row, "bfSpecRgstNo");
				if (no == null || items.put(no, row) != null)
					throw new IOException("Invalid pre-spec identifier");
			}
			if (items.size() == total)
				return List.copyOf(items.values());
		}
		throw new IOException("Incomplete pre-spec range");
	}

	private record Identity(String title, String agency, BigDecimal amount) {

		static Identity of(String title, String agency, BigDecimal amount) {
			if (title == null || title.isBlank() || agency == null || agency.isBlank()
					|| amount == null || amount.signum() <= 0)
				return null;

			return new Identity(title.replaceAll("\\s+", ""), agency.replaceAll("\\s+", ""), amount.stripTrailingZeros());
		}
	}

	static final class PlanIndex {

		private final Map<String, Plan> numbers = new HashMap<>();
		private final Map<Identity, List<Plan>> candidates = new HashMap<>();

		private final SpecModel model;

		PlanIndex(List<Plan> plans) {
			this(plans, null);
		}

		PlanIndex(List<Plan> plans, SpecModel model) {
			this.model = model;
			for (var plan : plans) {
				numbers.put(plan.no(), plan);
				var identity = Identity.of(plan.title(), plan.agency(), plan.amount());
				if (identity != null)
					candidates.computeIfAbsent(identity, ignored -> new java.util.ArrayList<>()).add(plan);
			}
		}

		// 과거 수집분도 신규 수집과 동일한 규칙으로 재판정한다.
		record Prediction(String planUid, String matchType) {}

		Prediction match(PreSpecMapper.Sample s) {
			return predict(s.ref(), s.title(), s.agency(), s.amount());
		}

		Spec match(JsonNode item) {
			String amount = value(item, "asignBdgtAmt");
			String agency = value(item, "rlDminsttNm");
			if (agency == null) agency = value(item, "orderInsttNm");
			var result = predict(value(item, "refNo"), value(item, "prdctClsfcNoNm"), agency,
					amount != null && amount.matches("[0-9]+(?:[.][0-9]+)?") ? new BigDecimal(amount) : null);
			return result == null ? null : describe(item, result.planUid(), result.matchType());
		}

		private Prediction predict(String ref, String title, String agency, BigDecimal budget) {
			Plan plan = numbers.get(ref);
			String type = "REFERENCE";

			if (plan == null) {
				// 참조번호가 다른 발주계획을 가리키면 유사한 사업으로 대신 연결하지 않는다.
				if (ref != null && ref.matches("R[0-9]{2}DD[0-9]+"))
					return null;

				var found = candidates.get(Identity.of(title, agency, budget));
				if (found != null) {
					if (found.size() != 1) return null;
					plan = found.getFirst();
					type = "CANDIDATE";
				} else {
					plan = model == null ? null : model.suggest(title, agency, budget);
					if (plan == null || !numbers.containsKey(plan.no())) return null;
					type = "MODEL";
				}
			}

			return new Prediction(plan.uid(), type);
		}

		Spec describe(JsonNode item, String planUid, String type) {
			var links = NoticeCollector.JSON.createArrayNode();
			for (int i = 1; i <= 5; i++) {
				String url = value(item, "specDocFileUrl" + i);
				if (url != null && (url.startsWith("https://") || url.startsWith("http://")))
					links.add(url);
			}

			var registered = LocalDateTime.parse(value(item, "rgstDt"), TIME);
			String amount = value(item, "asignBdgtAmt");
			String end = value(item, "opninRgstClseDt");
			String agency = value(item, "rlDminsttNm");

			return new Spec(Util.generateUID("SPC"), value(item, "bfSpecRgstNo"), planUid, type, registered,
					links.size(), value(item, "prdctClsfcNoNm"), agency == null ? value(item, "orderInsttNm") : agency,
					amount != null && amount.matches("[0-9]+(?:[.][0-9]+)?") ? new BigDecimal(amount) : null,
					end == null ? null : LocalDateTime.parse(end, TIME), links.toString(),
					Objects.toString(value(item, "refNo"), "").matches("R[0-9]{2}DD[0-9]+") ? value(item, "refNo") : null);
		}
	}
}

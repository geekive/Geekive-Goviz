package com.geekive.goviz.collect;

import static com.geekive.goviz.collect.NoticeCollector.value;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.geekive.goviz.mapper.LinkMapper;
import com.geekive.goviz.mapper.LinkMapper.Notice;
import com.geekive.goviz.mapper.LinkMapper.Result;
import com.geekive.goviz.mapper.PreSpecMapper;
import com.geekive.goviz.mapper.PreSpecMapper.Spec;

import tools.jackson.databind.JsonNode;

@Component
public class LinkCollector {

	private static final Logger log = LoggerFactory.getLogger(LinkCollector.class);
	private static final String API = "https://apis.data.go.kr/1230000/ao/CntrctProcssIntgOpenService/getCntrctProcssIntgOpenServc";

	private final LinkMapper links;
	private final CollectionStore store;
	private final PreSpecMapper specs;

	public LinkCollector(LinkMapper links, CollectionStore store, PreSpecMapper specs) {
		this.links = links;
		this.store = store;
		this.specs = specs;
	}

	private static boolean conflict(String left, String right) {
		return left != null && right != null && !left.equals(right);
	}

	// 같은 공고번호라도 다른 차수의 연계번호를 가져오지 않는다.
	static Result verify(Notice notice, JsonNode body) {
		String plan = null;
		String spec = null;
		boolean found = false;

		for (var row : body.path("items")) {
			if (!notice.no().equals(value(row, "bidNtceNo")) || !notice.ord().equals(value(row, "bidNtceOrd")))
				continue;

			String p = value(row, "orderPlanUntyNo");
			if (p == null)
				p = value(row, "orderPlanNo");
			String s = value(row, "bfSpecRgstNo");

			if (conflict(notice.plan(), p) || conflict(notice.spec(), s) || conflict(plan, p) || conflict(spec, s))
				return new Result(notice.no(), notice.ord(), p, s, "CONFLICT");

			found = true;
			if (p != null) plan = p;
			if (s != null) spec = s;
		}

		return new Result(notice.no(), notice.ord(), plan, spec, found ? "VERIFIED" : "EMPTY");
	}

	private static JsonNode get(String api, int division, String field, String no, String key) throws Exception {
		Thread.sleep(120);
		var body = NoticeCollector.lookup(api, division, field, no, key);
		int count = body.path("totalCount").asInt(-1);
		if (count < 0 || count != body.path("items").size())
			throw new IllegalStateException("Incomplete lookup");
		return body;
	}

	private static JsonNode detail(String api, String field, String no, String key) throws Exception {
		var items = get(api, 2, field, no, key).path("items");
		if (items.size() != 1 || !no.equals(value(items.get(0), field)))
			throw new IllegalStateException("Unconfirmed identifier");
		return items.get(0);
	}

	// 발주계획 API에 없는 경우 통합공개의 동일 계획번호로 확인한 공통 항목만 사용한다.
	private static Map<String, String> plan(String no, String key) throws Exception {
		var items = get(PlanCollector.API, 2, "orderPlanUntyNo", no, key).path("items");
		if (!items.isEmpty()) {
			if (items.size() != 1 || !no.equals(value(items.get(0), "orderPlanUntyNo")))
				throw new IllegalStateException("Ambiguous plan");

			var row = PlanCollector.row(items.get(0));
			row.put("fromNotice", "1");
			return row;
		}

		Map<String, String> result = null;
		for (var item : get(API, 3, "orderPlanNo", no, key).path("items")) {
			String number = value(item, "orderPlanUntyNo");
			if (!no.equals(number == null ? value(item, "orderPlanNo") : number))
				continue;

			String ym = value(item, "orderYm");
			if (ym == null || !ym.matches("[0-9]{4}-(0[1-9]|1[0-2])"))
				continue;

			var row = new java.util.HashMap<String, String>();
			row.put("orderPlanUntyNo", no);
			row.put("bizNm", value(item, "orderBizNm"));
			row.put("orderInsttNm", value(item, "orderInsttNm"));
			row.put("orderYear", ym.substring(0, 4));
			row.put("orderMnth", ym.substring(5));
			row.put("fromNotice", "2");
			if (result != null && !result.equals(row))
				throw new IllegalStateException("Conflicting plan details");
			result = row;
		}
		if (result == null)
			throw new IllegalStateException("No plan available");
		return result;
	}

	// 양쪽 번호가 동일 응답 행에 있어야 공식 근거로 인정한다.
	static List<LinkMapper.Evidence> evidence(LinkMapper.Target target, JsonNode body) {
		var rows = new ArrayList<LinkMapper.Evidence>();
		for (var row : body.path("items")) {
			String plan = value(row, "orderPlanUntyNo");
			if (plan == null) plan = value(row, "orderPlanNo");
			String spec = value(row, "bfSpecRgstNo");
			if (!target.no().equals("PLAN".equals(target.kind()) ? plan : spec))
				throw new IllegalArgumentException("Unexpected identifier");
			if (plan != null && spec != null)
				rows.add(new LinkMapper.Evidence(plan, spec, value(row, "bidNtceNo")));
		}
		return rows;
	}

	private void checkEarly(String key, int limit) throws InterruptedException {
		int errors = 0;
		for (var target : links.earlyTargets(limit)) {
			boolean plan = "PLAN".equals(target.kind());
			List<LinkMapper.Evidence> rows;
			try {
				rows = evidence(target, get(API, plan ? 3 : 2, plan ? "orderPlanNo" : "bfSpecRgstNo", target.no(), key));
				errors = 0;
			} catch (InterruptedException e) {
				throw e;
			} catch (Exception e) {
				links.checked(target, "ERROR");
				if (++errors >= 5) break;
				continue;
			}
			rows.forEach(links::remember);
			links.checked(target, rows.isEmpty() ? "EMPTY" : "FOUND");
		}
	}

	// 이전 수집 후 발주계획이 추가된 규격도 다시 비교한다.
	private void predictEarly() {
		var plans = specs.targets();
		var samples = specs.samples();
		var index = new PreSpecCollector.PlanIndex(plans, new SpecModel(plans, samples));
		for (var sample : samples) {
			if (sample.answer() != null) continue;
			var result = index.match(sample);
			specs.predict(sample.no(), result == null ? null : result.planUid(),
					result == null ? "STANDALONE" : result.matchType());
		}
	}

	public void refresh(String key, int limit) throws InterruptedException {
		if (key == null || key.isBlank())
			return;

		int errors = 0;
		for (var notice : links.pending(limit)) {
			Result result;
			try {
				result = verify(notice, get(API, 1, "bidNtceNo", notice.no(), key));
				errors = 0;
			} catch (InterruptedException e) {
				throw e;
			} catch (Exception e) {
				result = new Result(notice.no(), notice.ord(), null, null, "ERROR");
				errors++;
			}
			links.record(result);
			if (errors >= 5) break;
		}

		checkEarly(key, limit);
		log.info("통합공개 검증 종료. 발주계획 상세 조회 시작");
		List<Map<String, String>> plans = new ArrayList<>();
		for (String no : links.missingPlans().stream().limit(limit).toList()) {
			try {
				var row = plan(no, key);
				if (row.get("bizNm") == null) throw new IllegalStateException();
				plans.add(row);
			} catch (InterruptedException e) {
				throw e;
			} catch (Exception e) {
				log.warn("발주계획 상세 미확인 {}", no);
			}
			if (plans.size() >= 25) {
				store.savePlans(plans);
				plans.clear();
			}
		}
		store.savePlans(plans);

		log.info("사전규격 상세 조회 시작");
		var index = new PreSpecCollector.PlanIndex(specs.targets());
		List<Spec> rows = new ArrayList<>();
		for (String no : links.missingSpecs().stream().limit(limit).toList()) {
			try {
				var item = detail(PreSpecCollector.API, "bfSpecRgstNo", no, key);
				if (value(item, "prdctClsfcNoNm") == null) throw new IllegalStateException();
				var match = index.match(item);
				rows.add(match != null ? match : index.describe(item, null, "STANDALONE"));
			} catch (InterruptedException e) {
				throw e;
			} catch (Exception e) {
				log.warn("사전규격 상세 미확인 {}", no);
			}
			if (rows.size() >= 25) {
				specs.upsert(rows);
				rows.clear();
			}
		}
		if (!rows.isEmpty()) specs.upsert(rows);
		predictEarly();
	}
}

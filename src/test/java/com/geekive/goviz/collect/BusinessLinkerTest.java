package com.geekive.goviz.collect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.geekive.goviz.mapper.LinkMapper.*;

class BusinessLinkerTest {

	@Test
	void earlyLookupRequiresBothNumbersInTheSameRow() {
		var body = NoticeCollector.JSON.createObjectNode();
		var row = body.putArray("items").addObject().put("orderPlanNo", "P");
		var plan = new Target("PLAN", "P");
		assertTrue(LinkCollector.evidence(plan, body).isEmpty());
		row.put("bfSpecRgstNo", "S");
		var expected = List.of(new Evidence("P", "S", null));
		assertEquals(expected, LinkCollector.evidence(plan, body));
		assertEquals(expected, LinkCollector.evidence(new Target("SPEC", "S"), body));
		org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
				() -> LinkCollector.evidence(new Target("PLAN", "other"), body));
	}

	@Test
	void modelAbstainsWithoutEnoughEvidence() {
		var plan = new com.geekive.goviz.mapper.PreSpecMapper.Plan("uid", "no", "홈페이지 구축 용역", "기관", null, null);
		var model = new SpecModel(List.of(plan), List.of());
		org.junit.jupiter.api.Assertions.assertNull(model.suggest(plan.title(), plan.agency(), null));
	}

	@Test
	void onlySameRevisionCanConfirmReferences() {
		var notice = new Notice("N", "001", "P", null);
		var body = NoticeCollector.JSON.createObjectNode();
		var items = body.putArray("items");
		items.addObject().put("bidNtceNo", "N").put("bidNtceOrd", "000").put("orderPlanNo", "X");
		assertEquals("EMPTY", LinkCollector.verify(notice, body).status());

		var row = items.addObject().put("bidNtceNo", "N").put("bidNtceOrd", "001")
				.put("orderPlanUntyNo", "P").put("bfSpecRgstNo", "S");
		assertEquals(new Result("N", "001", "P", "S", "VERIFIED"), LinkCollector.verify(notice, body));
		row.put("orderPlanUntyNo", "Y");
		assertEquals("CONFLICT", LinkCollector.verify(notice, body).status());
	}

	@Test
	void sharedSpecLinksNoticesUnlessPlansConflict() {
		var nodes = List.of(new Source("P", "PLAN", null), new Source("Q", "PLAN", null),
				new Source("S", "SPEC", null), new Source("N", "NOTICE", null), new Source("M", "NOTICE", null));
		var edges = List.of(new Edge("N", "P"), new Edge("N", "S"), new Edge("M", "S"));
		var changes = BusinessLinker.resolve(nodes, edges);
		assertEquals(3, changes.size());
		assertTrue(changes.stream().allMatch(c -> "P".equals(c.master())));
		var ambiguous = new java.util.ArrayList<>(edges);
		ambiguous.add(new Edge("M", "Q"));
		assertTrue(BusinessLinker.resolve(nodes, ambiguous).isEmpty());
	}
}

package com.geekive.goviz.collect;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.geekive.goviz.collect.PreSpecCollector.PlanIndex;
import com.geekive.goviz.mapper.PreSpecMapper.Plan;

import tools.jackson.databind.node.ObjectNode;

class PreSpecCollectorTest {

	private final Plan plan = new Plan("P1", "R26DD001", "웹 구축", "기관", new BigDecimal("100.00"), null);

	private ObjectNode row() {
		return NoticeCollector.JSON.createObjectNode()
				.put("bfSpecRgstNo", "R26BD001")
				.put("prdctClsfcNoNm", "웹구축")
				.put("rlDminsttNm", "기관")
				.put("asignBdgtAmt", "100")
				.put("rgstDt", "2026-12-28 10:00:00");
	}

	@Test
	void directReferenceCountsOnlyPublishedLinks() {
		var spec = new PlanIndex(List.of(plan)).match(row().put("refNo", plan.no())
				.put("specDocFileUrl1", " ").put("specDocFileUrl5", "https://www.g2b.go.kr/file"));

		assertEquals("REFERENCE", spec.matchType());
		assertEquals(1, spec.fileCount());
		assertEquals(plan.uid(), spec.planUid());
	}

	@Test
	void candidateNeedsUniqueTitleAgencyAndBudget() {
		var index = new PlanIndex(List.of(plan));
		var spec = index.match(row());

		assertEquals("CANDIDATE", spec.matchType());
		assertEquals(0, spec.fileCount());
		assertNull(index.match(row().put("asignBdgtAmt", "101")));
		assertNull(index.match(row().put("rlDminsttNm", "다른 기관")));
		assertNull(index.match(row().put("refNo", "R26DD002")));

		var other = new Plan("P2", "R26DD002", plan.title(), plan.agency(), plan.amount(), null);
		assertNull(new PlanIndex(List.of(plan, other)).match(row()));
	}
}

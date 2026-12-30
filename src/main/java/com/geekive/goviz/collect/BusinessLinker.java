package com.geekive.goviz.collect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.geekive.goviz.common.Util;
import com.geekive.goviz.mapper.BusinessMapper;
import com.geekive.goviz.mapper.LinkMapper;
import com.geekive.goviz.mapper.LinkMapper.Alias;
import com.geekive.goviz.mapper.LinkMapper.Edge;
import com.geekive.goviz.mapper.LinkMapper.Source;

@Component
public class BusinessLinker {

	private final BusinessMapper businesses;
	private final LinkMapper links;

	public BusinessLinker(BusinessMapper businesses, LinkMapper links) {
		this.businesses = businesses;
		this.links = links;
	}

	// 별도 원천번호를 보존한다. 계획 → 규격 → 공고 순으로 대표 UID를 결정한다.
	@Transactional
	public void reconcile() {
		var missing = links.unregisteredSpecs().stream()
				.map(no -> Map.of("businessUid", Util.generateUID("BIZ"), "sourceNo", no)).toList();

		for (int i = 0; i < missing.size(); i += 500)
			businesses.ensure("SPEC", missing.subList(i, Math.min(i + 500, missing.size())));

		var changes = resolve(links.sources(), links.edges());
		for (int i = 0; i < changes.size(); i += 200)
			links.assign(changes.subList(i, Math.min(i + 200, changes.size())));

		links.syncNotices();
		links.syncSpecs();
		links.snapshot();
	}

	static List<Alias> resolve(List<Source> sources, List<Edge> edges) {
		Map<String, Source> nodes = new HashMap<>();
		Map<String, Set<String>> adjacent = new HashMap<>();
		for (var source : sources) {
			nodes.put(source.uid(), source);
			adjacent.put(source.uid(), new HashSet<>());
		}
		for (var edge : edges) {
			adjacent.get(edge.leftUid()).add(edge.rightUid());
			adjacent.get(edge.rightUid()).add(edge.leftUid());
		}

		var priority = Comparator.comparingInt((Source s) -> switch (s.kind()) {
			case "PLAN" -> 0;
			case "SPEC" -> 1;
			default -> 2;
		}).thenComparing(Source::uid);

		var changes = new ArrayList<Alias>();
		Set<String> seen = new HashSet<>();
		for (var node : sources) {
			if (!seen.add(node.uid()))
				continue;

			List<Source> group = new ArrayList<>();
			group.add(node);
			for (int i = 0; i < group.size(); i++) {
				for (String next : adjacent.get(group.get(i).uid())) {
					if (seen.add(next))
						group.add(nodes.get(next));
				}
			}

			// 서로 다른 계획 두 개를 간접 연결로 합치지 않는다.
			boolean ambiguous = group.stream().filter(s -> "PLAN".equals(s.kind())).count() > 1;
			var root = group.stream().min(priority).orElseThrow();
			for (var member : group) {
				String master = ambiguous || member == root ? null : root.uid();
				if (!java.util.Objects.equals(master, member.master()))
					changes.add(new Alias(member.uid(), master));
			}
		}
		return changes;
	}
}

package com.geekive.goviz.collect;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

import com.geekive.goviz.mapper.PreSpecMapper.Plan;
import com.geekive.goviz.mapper.PreSpecMapper.Sample;

// 공식 정답이 하나인 규격과 같은 기관의 다른 계획을 이용한 로컬 로지스틱 회귀.
final class SpecModel {
	private record Example(double[] x, int label) {}
	private final Map<String, List<Plan>> agencies = new HashMap<>();
	private final double[] weights = new double[4];
	private static final Pattern YEAR = Pattern.compile("20[0-9]{2}");

	SpecModel(List<Plan> plans, List<Sample> samples) {
		for (var p : plans)
			agencies.computeIfAbsent(clean(p.agency()), ignored -> new ArrayList<>()).add(p);

		var examples = new ArrayList<Example>();
		int positives = 0;
		for (var s : samples) {
			if (s.answer() == null || clean(s.agency()).isEmpty()) continue;
			var group = agencies.getOrDefault(clean(s.agency()), List.of());
			if (group.stream().noneMatch(p -> p.no().equals(s.answer()))) continue;
			for (var p : group) {
				int label = p.no().equals(s.answer()) ? 1 : 0;
				positives += label;
				examples.add(new Example(features(p, s.title(), s.amount()), label));
			}
		}
		if (positives < 20 || examples.size() - positives < 20) return;

		for (int epoch = 0; epoch < 200; epoch++) {
			double[] gradient = new double[weights.length];
			for (var example : examples) {
				double error = example.label - score(example.x);
				for (int i = 0; i < weights.length; i++)
					gradient[i] += error * example.x[i];
			}
			for (int i = 0; i < weights.length; i++)
				weights[i] += gradient[i] / examples.size() - 0.001 * weights[i];
		}
	}

	private static String clean(String value) {
		return Objects.toString(value, "").toLowerCase(Locale.ROOT).replaceAll("[^가-힣a-z0-9]", "");
	}

	private static Set<String> pairs(String title) {
		Set<String> result = new HashSet<>();
		for (int i = 1; i < title.length(); i++) result.add(title.substring(i-1, i+1));
		return result;
	}

	private static double[] features(Plan plan, String title, BigDecimal amount) {
		var a = pairs(clean(plan.title()));
		var b = pairs(clean(title));
		int total = a.size() + b.size();
		a.retainAll(b);
		double similarity = 2.0 * a.size() / Math.max(total, 1);
		double ratio = 0;
		if (amount != null && plan.amount() != null && amount.signum() > 0 && plan.amount().signum() > 0)
			ratio = amount.min(plan.amount()).doubleValue() / amount.max(plan.amount()).doubleValue();
		return new double[] { 1, 2 * similarity - 1, ratio, ratio == 1 ? 1 : 0 };
	}

	private double score(double[] x) {
		double z = 0;
		for (int i = 0; i < weights.length; i++) z += weights[i] * x[i];
		return 1 / (1 + Math.exp(-z));
	}

	Plan suggest(String title, String agency, BigDecimal amount) {
		if (clean(agency).isEmpty() || clean(title).length() < 6) return null;
		Plan best = null;
		double first = 0, second = 0;
		for (var p : agencies.getOrDefault(clean(agency), List.of())) {
			var a = YEAR.matcher(title);
			var b = YEAR.matcher(Objects.toString(p.title(), ""));
			if (a.find() && b.find() && !a.group().equals(b.group())) continue;
			double[] x = features(p, title, amount);
			if (x[1] < 0.4 || (x[2] < 0.75 && x[1] < 0.90)) continue;
			double score = score(x);
			if (score > first) {
				second = first;
				first = score;
				best = p;
			} else second = Math.max(second, score);
		}
		return first >= 0.90 && first - second >= 0.12 ? best : null;
	}
}

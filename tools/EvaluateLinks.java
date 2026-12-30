package com.geekive.goviz.collect;
import java.util.HashMap;
import java.time.LocalDateTime;
import com.geekive.goviz.mapper.PreSpecMapper;
import org.mybatis.spring.*;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.*;
import org.springframework.jdbc.core.JdbcTemplate;

public class EvaluateLinks {
	public static void main(String[] args) throws Exception {
		var p = com.geekive.goviz.config.LocalSettings.load();
		var source = new DriverManagerDataSource(p.getProperty("spring.datasource.url"),
				p.getProperty("spring.datasource.username"),p.getProperty("spring.datasource.password"));
		var factory = new SqlSessionFactoryBean();
		factory.setDataSource(source);
		factory.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/**/*.xml"));
		var session = new SqlSessionTemplate(factory.getObject());
		var mapper = session.getMapper(PreSpecMapper.class);
		var plans = mapper.targets();
		var pairs = mapper.samples().stream().filter(s -> s.answer() != null).toList();
		var jdbc = new JdbcTemplate(source);
		var dates = new HashMap<String, LocalDateTime>();
		jdbc.query("SELECT PLAN_NO, POSTED_AT FROM ORDER_PLAN WHERE POSTED_AT IS NOT NULL", r -> {
			dates.put(r.getString(1), r.getTimestamp(2).toLocalDateTime());
		});
		var published = new HashMap<String, LocalDateTime>();
		jdbc.query("SELECT SPEC_NO, REGISTERED_AT FROM PRE_SPEC WHERE REGISTERED_AT IS NOT NULL", r -> {
			published.put(r.getString(1), r.getTimestamp(2).toLocalDateTime());
		});

		// 평가 대상과 동일한 발주계획의 모든 규격을 학습에서 제외한다.
		for (boolean dated : new boolean[]{false, true}) {
			for (boolean model : new boolean[]{false, true}) {
				int right = 0, wrong = 0, missed = 0, unavailable = 0;
				for (var sample : pairs) {
					var training = pairs.stream().filter(x -> !x.answer().equals(sample.answer())).toList();
					var options = plans.stream().filter(x -> !dated || (dates.containsKey(x.no())
							&& published.containsKey(sample.no())
							&& !dates.get(x.no()).isAfter(published.get(sample.no())))).toList();
					if (options.stream().noneMatch(x -> x.no().equals(sample.answer()))) unavailable++;
					var index = new PreSpecCollector.PlanIndex(options, model ? new SpecModel(options, training) : null);
					var guess = index.match(sample);
					if (guess == null) missed++;
					else if (options.stream().anyMatch(x -> x.uid().equals(guess.planUid())
							&& x.no().equals(sample.answer()))) right++;
					else wrong++;
				}
				System.out.printf("dated=%s model=%s total=%d correct=%d wrong=%d missed=%d unavailable=%d%n",
						dated, model, pairs.size(), right, wrong, missed, unavailable);
			}
		}
	}
}

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Properties;

import org.springframework.jdbc.datasource.DriverManagerDataSource;

import com.geekive.goviz.collect.NoticeCollector;

public class ImportNotices {

	public static void main(String[] args) throws Exception {
		Properties props = com.geekive.goviz.config.LocalSettings.load();
		String key = props.getProperty("goviz.service-key");
		var		source	= new DriverManagerDataSource(props.getProperty("spring.datasource.url"),
				props.getProperty("spring.datasource.username"), props.getProperty("spring.datasource.password"));
		var		store	= com.geekive.goviz.collect.ManualCollection.store(source);
		int		days	= args.length == 0 ? 1 : Integer.parseInt(args[0]);
		if (days < 1 || days > 7)
			throw new IllegalArgumentException("days: 1..7");
		var today = LocalDate.now(ZoneId.of("Asia/Seoul"));

		for (int i = 0; i < days; i++) {
			var day = today.minusDays(i);
			System.out.println(day + " " + NoticeCollector.collectDay(store, key, day));
		}
	}
}

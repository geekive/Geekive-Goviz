package com.geekive.goviz.collect;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class ClassificationTest {

	private static final Path MAIN = Path.of("src/main");

	@Test
	void discoveryOptionsMatchAllClassificationLabels() throws Exception {
		String page = Files.readString(MAIN.resolve("webapp/WEB-INF/jsp/home.jsp"));
		String sql = Files.readString(MAIN.resolve("resources/mapper/NoticeMapper.xml"));
		String rules = sql.substring(sql.indexOf("<sql id=\"classification\">"), sql.indexOf("<sql id=\"notices\">"));
		int work = rules.indexOf("END AS category");

		checkLabels(page, "category", rules.substring(0, work));
		checkLabels(page, "work", rules.substring(work));
	}

	private void checkLabels(String page, String name, String sql) {
		int start = page.indexOf("<select name=\"" + name + "\">");
		String select = page.substring(start, page.indexOf("</select>", start));
		Set<String> options = new LinkedHashSet<>();
		Set<String> labels = new LinkedHashSet<>();

		Pattern.compile("<option>([^<]+)</option>").matcher(select).results()
				.forEach(m -> options.add(m.group(1)));
		Pattern.compile("(?:THEN |, )'([^']+)'(?:, NULL|\\)|\\s+ELSE)").matcher(sql).results()
				.forEach(m -> labels.add(m.group(1)));

		assertFalse(options.isEmpty());
		assertEquals(options, labels);
	}
}

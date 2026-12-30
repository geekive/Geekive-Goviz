package com.geekive.goviz.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

// 수동 수집 및 평가 도구도 웹 애플리케이션과 같은 파일을 사용한다.
public final class LocalSettings {
	private LocalSettings() {}

	public static Properties load() throws IOException {
		var settings = new Properties();
		try (var input = Files.newInputStream(Path.of("src/main/resources/goviz-local.properties"))) {
			settings.load(input);
		}
		return settings;
	}
}

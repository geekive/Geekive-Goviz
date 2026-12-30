package com.geekive.goviz.auth;

import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

// 한 서버에서 로그인 시도와 인증 메일 발송량을 제한한다.
@Component
public class AttemptLimits {
	private record Window(long until, int count) {}
	private final Map<String, Window> windows = new HashMap<>();

	public synchronized boolean allow(String key, int maximum, int seconds) {
		long now = System.currentTimeMillis();
		Window w = windows.get(key);
		if (w == null || w.until <= now) {
			if (windows.size() >= 10000) {
				windows.values().removeIf(v -> v.until <= now);
				if (windows.size() >= 10000) return false;
			}
			w = new Window(now + seconds * 1000L, 0);
		}
		if (w.count >= maximum) return false;
		windows.put(key, new Window(w.until, w.count + 1));
		return true;
	}
}

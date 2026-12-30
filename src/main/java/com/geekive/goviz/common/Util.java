package com.geekive.goviz.common;

import java.util.UUID;

public final class Util {

	private Util() {
	}

	public static String generateUID(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().replace("-", "");
	}
}

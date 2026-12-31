package com.geekive.goviz.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.geekive.goviz.auth.LoginHistory;

@RestController
public class LoginHistoryController {
	private final LoginHistory history;

	public LoginHistoryController(LoginHistory history) {
		this.history = history;
	}

	@GetMapping("/account/logins")
	public ResponseEntity<List<LoginHistory.Entry>> logins(Principal principal) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(history.recent(principal.getName()));
	}
}

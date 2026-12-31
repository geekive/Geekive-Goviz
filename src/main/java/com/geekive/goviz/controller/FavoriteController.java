package com.geekive.goviz.controller;

import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.geekive.goviz.favorite.FavoriteService;

@RestController
public class FavoriteController {
	private final FavoriteService favorites;

	public FavoriteController(FavoriteService favorites) {
		this.favorites = favorites;
	}

	@PostMapping("/notices/favorite")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void change(Principal principal, @RequestParam("row") String row, @RequestParam("save") boolean save) {
		favorites.change(principal.getName(), row, save);
	}
}
